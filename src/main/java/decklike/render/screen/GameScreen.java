package decklike.render.screen;

import com.googlecode.lanterna.Symbols;
import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TextCharacter;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import decklike.Game;
import decklike.TextUtil;
import decklike.option.KeyList;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;

import java.awt.event.KeyEvent;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;


public abstract class GameScreen {
    protected Game game;
    protected Screen window;
    protected KeyStroke keyStroke;
    protected KeyEvent keyEvent; //I don't think anything uses this.

    public static final TextColor DISTINGUISHABLE_WHITE = new TextColor.RGB(135, 135, 135);
    protected TextColor borderColour = TextColor.ANSI.YELLOW;
    protected final TextColor backColour = TextColor.ANSI.BLACK;

    //String here is translation key.
    protected final Object2ObjectLinkedOpenHashMap<String, HelpKeybind> keybindHelps = new Object2ObjectLinkedOpenHashMap<>();
    protected boolean keybindHelpsShown = false;
    protected short helpsScroll = 0;


    public GameScreen(Game game, Screen window) {
        this.game = game;
        this.window = window;

        keybindHelps.put("menu.help", (k)->String.valueOf(k.help));
        keybindHelps.put("menu.text_screenshot", (k)->String.valueOf(k.textScreenshot));
        //keybindHelps.put("word.navigate", (l)->"←→↑↓");
        //keybindHelps.put("word.enter", (l)->"ENTER");
        //keybindHelps.put("word.cancel", (l)->"ESC");
        keybindHelps.put("menu.auxiliary_enter", (l)->String.valueOf(l.auxEnter));
        keybindHelps.put("menu.auxiliary_cancel", (l)->String.valueOf(l.auxCancel));

        //Empty any remnants of the previous screen, if any.
        flushBox(window.newTextGraphics(), (short)window.getTerminalSize().getColumns(),
                (short)window.getTerminalSize().getRows(), (short)0, (short)0, backColour);
    }

    public void display(TextGraphics textG) {
        drawBorders(textG);
    }

    protected void drawBorders(TextGraphics textG) {
        int width = window.getTerminalSize().getColumns()-1;
        int height = window.getTerminalSize().getRows()-1;

        //Draw border
        //Corners
        textG.setBackgroundColor(backColour);
        textG.setForegroundColor(borderColour);
        textG.setCharacter(0, 0, Symbols.DOUBLE_LINE_TOP_LEFT_CORNER);
        textG.setCharacter(width, 0, Symbols.DOUBLE_LINE_TOP_RIGHT_CORNER);
        textG.setCharacter(0, height-1, Symbols.DOUBLE_LINE_BOTTOM_LEFT_CORNER);
        textG.setCharacter(width, height-1, Symbols.DOUBLE_LINE_BOTTOM_RIGHT_CORNER);
        //Border lines
        textG.drawLine(1, 0, width-1, 0,
                new TextCharacter(Symbols.DOUBLE_LINE_HORIZONTAL).withForegroundColor(borderColour));
        textG.drawLine(1, height-1, width-1, height-1,
                new TextCharacter(Symbols.DOUBLE_LINE_HORIZONTAL).withForegroundColor(borderColour));
        textG.drawLine(0, 1, 0, height-2,
                new TextCharacter(Symbols.DOUBLE_LINE_VERTICAL).withForegroundColor(borderColour));
        textG.drawLine(width, 1, width, height-2,
                new TextCharacter(Symbols.DOUBLE_LINE_VERTICAL).withForegroundColor(borderColour));
    }

    public void flushBox(TextGraphics textG, short boxLen, short boxHeight, short boxStartX, short boxStartY,
                         TextColor backgroundColour) {
        textG.setBackgroundColor(backgroundColour);
        short boxEndY = (short)(boxStartY+boxHeight);
        short boxEndX = (short)(boxStartX+boxLen);
        for(int y = boxStartY; y < boxEndY; y++) {
            for(int x = boxStartX; x < boxEndX; x++) {
                textG.setCharacter(x, y, ' ');
            }
        }
    }

    public void displayKeybindPopup(TextGraphics textG) {
        String[] translations = new String[keybindHelps.size()];
        int i = 0;
        String desc;
        String bind;
        int longest = 0;
        for(Object2ObjectMap.Entry<String, HelpKeybind> entry : keybindHelps.object2ObjectEntrySet()) {
            bind = entry.getValue().onTrigger(game.getSettings().keys);
            if(!bind.isEmpty() && bind.isBlank()) {bind = TextUtil.translate("menu.keys.space");}
            desc = TextUtil.translate(entry.getKey());

            translations[i] = bind + " - " + desc;
            longest = Math.max(longest, translations[i].length());
            i++;
        }

        TerminalSize size = textG.getSize();

        int interiorLength = Math.min(size.getColumns()-2, longest);
        int interiorStartX = size.getColumns()/2-interiorLength/2;
        int interiorStartY = Math.max(0,size.getRows()/2-translations.length/2);
        i = helpsScroll;

        //Flush box
        flushBox(textG, (short)interiorLength, (short)translations.length, (short)interiorStartX, (short)interiorStartY, TextColor.ANSI.BLACK);

        //Write strings.
        textG.setForegroundColor(TextColor.ANSI.YELLOW_BRIGHT).setBackgroundColor(TextColor.ANSI.BLACK);
        for(int y = interiorStartY; i < translations.length; i++, y++) {
            textG.putString(interiorStartX, y, translations[i]);
        }

        //Corners
        TextColor cornerColour = TextColor.ANSI.YELLOW_BRIGHT;
        textG.setForegroundColor(cornerColour);
        textG.setCharacter(interiorStartX-1, interiorStartY-1, Symbols.DOUBLE_LINE_TOP_LEFT_CORNER);
        textG.setCharacter(interiorStartX+interiorLength, interiorStartY-1, Symbols.DOUBLE_LINE_TOP_RIGHT_CORNER);
        textG.setCharacter(interiorStartX-1, interiorStartY+translations.length, Symbols.DOUBLE_LINE_BOTTOM_LEFT_CORNER);
        textG.setCharacter(interiorStartX+interiorLength, interiorStartY+translations.length, Symbols.DOUBLE_LINE_BOTTOM_RIGHT_CORNER);

        //Borders
        TextColor borderColour = TextColor.ANSI.YELLOW;
        textG.drawLine(interiorStartX, interiorStartY-1, interiorStartX+interiorLength-1, interiorStartY-1,
                new TextCharacter(Symbols.DOUBLE_LINE_HORIZONTAL).withForegroundColor(borderColour));
        textG.drawLine(interiorStartX, interiorStartY+translations.length, interiorStartX+interiorLength-1, interiorStartY+translations.length,
                new TextCharacter(Symbols.DOUBLE_LINE_HORIZONTAL).withForegroundColor(borderColour));
        textG.drawLine(interiorStartX-1, interiorStartY, interiorStartX-1, interiorStartY+translations.length-1,
                new TextCharacter(Symbols.DOUBLE_LINE_VERTICAL).withForegroundColor(borderColour));
        textG.drawLine(interiorStartX+interiorLength, interiorStartY, interiorStartX+interiorLength, interiorStartY+translations.length-1,
                new TextCharacter(Symbols.DOUBLE_LINE_VERTICAL).withForegroundColor(borderColour));
    }

    /**
     * //Fulfills the key queue and polls for current keyStroke.
     * @throws IOException Polls lanterna input for keystroke.
     */
    public void handleInput() throws IOException {
        keyStroke = window.pollInput(); //Set current keystroke.
        //If the player closes the tab, the application should not continue as a ghost.
        KeyList keys = game.getSettings().keys;
        if(keyStroke != null) {
            if(keyStroke.getKeyType() == KeyType.EOF) {
                game.quit();
            } else if(keyStroke.getKeyType() == KeyType.Character) {
                if(keyStroke.getCharacter() == keys.textScreenshot) {
                    saveScreenshot();
                }
                if(keyStroke.getCharacter() == keys.help) {
                    keybindHelpsShown = !keybindHelpsShown;
                } else if(keybindHelpsShown && keyStroke.getCharacter() == keys.scrollLeft1) {
                    if(helpsScroll > 0) {helpsScroll--;}
                } else if(keybindHelpsShown && keyStroke.getCharacter() == keys.scrollRight1) {
                    helpsScroll++;
                    short limit = (short)(Math.max(0, keybindHelps.size()-window.getTerminalSize().getRows()));
                    if(helpsScroll > limit) {helpsScroll = limit;}
                } else { //Any other key will disable helps.
                    keybindHelpsShown = false;
                }
            } else { //Any other key will disable helps.
                keybindHelpsShown = false;
            }
        }
    }

    public String saveScreenshot() {
        try {
            Files.createDirectories(Paths.get("./screenshots/")); //Create directory if it doesn't exist.

            FileOutputStream outputStream = new FileOutputStream("./screenshots/screenshot-"+TextUtil.standardDateFormat()+".txt");

            byte[] strToBytes = window.toString().getBytes();
            outputStream.write(strToBytes);

            outputStream.close();
            return this.window.toString();
        } catch(IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void setKeyEvent(KeyEvent event) {this.keyEvent = event;}

    public boolean isKeybindHelpsShown() {return keybindHelpsShown;}
}
