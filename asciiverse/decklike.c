/* decklike.exe: starts Decklike on Windows with the Java runtime beside it.
 *
 * Java can neither switch the console to single keys nor see its size, so this
 * program does: it puts the console in VT mode, hands the keys to the game
 * through a pipe, and restores the console afterwards. The other end is
 * LauncherTerminal.java. Extra Java options go in DECKLIKE_JAVA_OPTS.
 *
 *   clang -O2 -municode -o decklike.exe decklike.c      (MinGW)
 */
#define WIN32_LEAN_AND_MEAN
#ifndef UNICODE
#define UNICODE
#endif
#include <windows.h>
#include <stdio.h>
#include <stdlib.h>
#include <wchar.h>

#ifndef ENABLE_VIRTUAL_TERMINAL_INPUT
#define ENABLE_VIRTUAL_TERMINAL_INPUT 0x0200
#endif
#ifndef ENABLE_VIRTUAL_TERMINAL_PROCESSING
#define ENABLE_VIRTUAL_TERMINAL_PROCESSING 0x0004
#endif

#define LONGEST 32768

static HANDLE console_in, console_out, to_game;

static COORD window_size(void)
{
    CONSOLE_SCREEN_BUFFER_INFO info;
    COORD size = {80, 24};
    if (GetConsoleScreenBufferInfo(console_out, &info)) {
        size.X = info.srWindow.Right - info.srWindow.Left + 1;
        size.Y = info.srWindow.Bottom - info.srWindow.Top + 1;
    }
    return size;
}

/* Sends what is typed, a burst at a time so that an escape sequence stays
 * whole, and the window's size whenever it changes. */
static DWORD WINAPI send_keys(LPVOID start)
{
    static INPUT_RECORD events[256];
    static WCHAR typed[4096];
    static char bytes[4 * 4096];
    COORD size = *(COORD *)start;
    WCHAR half = 0;
    for (;;) {
        DWORD count = 0, sent;
        int length = 0, n;
        if (WaitForSingleObject(console_in, 250) == WAIT_OBJECT_0) {
            if (half)
                typed[length++] = half;
            half = 0;
            while (length < 2048 && GetNumberOfConsoleInputEvents(console_in, &count) && count) {
                if (!ReadConsoleInputW(console_in, events, 256, &count))
                    return 0;
                for (DWORD i = 0; i < count; i++) {
                    KEY_EVENT_RECORD *key = &events[i].Event.KeyEvent;
                    if (events[i].EventType != KEY_EVENT || !key->bKeyDown || !key->uChar.UnicodeChar)
                        continue;
                    for (int k = 0; k < (key->wRepeatCount ? key->wRepeatCount : 1); k++)
                        if (length < 4095)
                            typed[length++] = key->uChar.UnicodeChar;
                }
            }
            if (length && IS_HIGH_SURROGATE(typed[length - 1]))
                half = typed[--length];
            n = WideCharToMultiByte(CP_UTF8, 0, typed, length, bytes, sizeof bytes, NULL, NULL);
            if (n > 0 && !WriteFile(to_game, bytes, n, &sent, NULL))
                return 0;
        }
        COORD now = window_size();
        if (now.X != size.X || now.Y != size.Y) {
            size = now;
            n = snprintf(bytes, sizeof bytes, "\xff%d;%d\n", size.X, size.Y);
            if (!WriteFile(to_game, bytes, n, &sent, NULL))
                return 0;
        }
    }
}

static int fail(const char *what)
{
    fprintf(stderr, "decklike: %s (error %lu)\n", what, GetLastError());
    return 1;
}

/* What follows the program's own name on the command line, as it was typed. */
static const WCHAR *arguments(void)
{
    const WCHAR *line = GetCommandLineW();
    BOOL quoted = FALSE;
    for (; *line && (quoted || (*line != L' ' && *line != L'\t')); line++)
        if (*line == L'"')
            quoted = !quoted;
    return line;
}

static void set_default(const WCHAR *name, const WCHAR *value)
{
    WCHAR set[2];
    if (!GetEnvironmentVariableW(name, set, 2))
        SetEnvironmentVariableW(name, value);
}

/* The player's folder, made when missing: saves and settings go in
 * the current folder. */
static BOOL state_folder(WCHAR *path)
{
    DWORD length = GetEnvironmentVariableW(L"XDG_STATE_HOME", path, LONGEST - 32);
    if (!length)
        length = GetEnvironmentVariableW(L"LOCALAPPDATA", path, LONGEST - 32);
    if (!length || length >= LONGEST - 32)
        return FALSE;
    CreateDirectoryW(path, NULL);
    wcscat(path, L"\\decklike");
    return CreateDirectoryW(path, NULL) || GetLastError() == ERROR_ALREADY_EXISTS;
}

int wmain(void)
{
    static WCHAR folder[LONGEST], line[LONGEST], options[LONGEST], state[LONGEST];
    DWORD old_in, old_out, code = 1;
    UINT old_page = GetConsoleOutputCP();
    HANDLE from_launcher, job;
    SECURITY_ATTRIBUTES inherit = {sizeof inherit, NULL, TRUE};
    JOBOBJECT_EXTENDED_LIMIT_INFORMATION limits = {0};
    STARTUPINFOW start = {0};
    PROCESS_INFORMATION game;

    console_in = GetStdHandle(STD_INPUT_HANDLE);
    console_out = GetStdHandle(STD_OUTPUT_HANDLE);
    if (!GetConsoleMode(console_in, &old_in) || !GetConsoleMode(console_out, &old_out)) {
        fprintf(stderr, "decklike: start it in a terminal\n");
        return 1;
    }

    DWORD length = GetModuleFileNameW(NULL, folder, LONGEST);
    if (!length || length == LONGEST)
        return fail("cannot find its own folder");
    *wcsrchr(folder, L'\\') = 0;
    if (!GetEnvironmentVariableW(L"DECKLIKE_JAVA_OPTS", options, LONGEST))
        options[0] = 0;
    if (!state_folder(state))
        return fail("cannot make the folder for saves");
    COORD size = window_size();
    if (_snwprintf(line, LONGEST - 1,
            L"\"%ls\\lib\\runtime\\bin\\java.exe\" -Djava.awt.headless=true -XX:+UseSerialGC "
            L"-Ddecklike.console=%dx%d %ls -jar \"%ls\\lib\\decklike.jar\"%ls",
            folder, size.X, size.Y, options, folder, arguments()) < 0)
        return fail("the command line is too long");
    /* every Windows console that has VT mode shows 24-bit color */
    set_default(L"COLORTERM", L"truecolor");
    set_default(L"TERM", L"xterm-256color");

    if (!CreatePipe(&from_launcher, &to_game, &inherit, 65536))
        return fail("no pipe");
    SetHandleInformation(to_game, HANDLE_FLAG_INHERIT, 0);
    start.cb = sizeof start;
    start.dwFlags = STARTF_USESTDHANDLES;
    start.hStdInput = from_launcher;
    start.hStdOutput = console_out;
    start.hStdError = GetStdHandle(STD_ERROR_HANDLE);
    SetHandleInformation(start.hStdOutput, HANDLE_FLAG_INHERIT, HANDLE_FLAG_INHERIT);
    SetHandleInformation(start.hStdError, HANDLE_FLAG_INHERIT, HANDLE_FLAG_INHERIT);

    if (!SetConsoleMode(console_in, ENABLE_EXTENDED_FLAGS | ENABLE_VIRTUAL_TERMINAL_INPUT))
        return fail("this console has no VT mode; it needs Windows 10 or newer");
    SetConsoleMode(console_out, old_out | ENABLE_PROCESSED_OUTPUT | ENABLE_VIRTUAL_TERMINAL_PROCESSING);
    SetConsoleOutputCP(CP_UTF8);

    /* the game ends with this program, however this program ends */
    job = CreateJobObjectW(NULL, NULL);
    limits.BasicLimitInformation.LimitFlags = JOB_OBJECT_LIMIT_KILL_ON_JOB_CLOSE;
    SetInformationJobObject(job, JobObjectExtendedLimitInformation, &limits, sizeof limits);

    if (CreateProcessW(NULL, line, NULL, NULL, TRUE, CREATE_SUSPENDED, NULL, state, &start, &game)) {
        AssignProcessToJobObject(job, game.hProcess);
        ResumeThread(game.hThread);
        CloseHandle(from_launcher);
        CreateThread(NULL, 0, send_keys, &size, 0, NULL);
        WaitForSingleObject(game.hProcess, INFINITE);
        GetExitCodeProcess(game.hProcess, &code);
    } else {
        fail("cannot start lib\\runtime\\bin\\java.exe");
    }

    SetConsoleOutputCP(old_page);
    SetConsoleMode(console_out, old_out);
    SetConsoleMode(console_in, old_in | ENABLE_EXTENDED_FLAGS);
    return (int)code;
}
