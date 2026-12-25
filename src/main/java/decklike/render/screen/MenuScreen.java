package decklike.render.screen;

import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import decklike.Game;
import decklike.TextUtil;
import decklike.assets.AudioManager;
import decklike.assets.AudioType;
import decklike.option.KeyList;

import java.io.IOException;
import java.util.List;

public abstract class MenuScreen extends GameScreen {
    protected GameScreen returnScreen;

    protected AudioManager audioMan;

    protected final short boxStartX;
    protected final short boxStartY;
    protected short boxLength;
    protected short boxHeight;

    protected boolean overflow;

    protected final List<MenuOption> options;
    protected int cursorIndex;
    protected int previousCursorIndex;
    protected boolean typing;

    protected int scroll;

    protected boolean tooltipsEnabled = true;
    protected String currentTooltip;

    public MenuScreen(GameScreen returnScreen, Game game, Screen window, List<MenuOption> options) {
        super(game, window);
        this.returnScreen = returnScreen;
        this.options = options;

        this.audioMan = game.getAudioManager();

        boxStartX = 1;
        boxStartY = 1;
        scroll = 0;

        if(options != null && !options.isEmpty()) {
            currentTooltip = options.get(cursorIndex).tooltip;
        }
    }

    @Override
    public void display(TextGraphics textG) {
        super.display(textG);

        textG.setBackgroundColor(backColour);

        boxLength = (short)(window.getTerminalSize().getColumns()-2);
        boxHeight = (short)(window.getTerminalSize().getRows()-3);

        flushBox(textG, (short)(window.getTerminalSize().getColumns()-2),
                (short)(window.getTerminalSize().getRows()-3), boxStartX, boxStartY, backColour);

        if(options != null && !options.isEmpty()) {
            displayOptions(textG);
        }

        displayExtra(textG);
    }

    private void displayOptions(TextGraphics textG) {
        int rowsOfOptions = Math.min(options.size(), boxHeight);
        scroll = Math.max(0, Math.min(options.size()-boxHeight, cursorIndex+1-boxHeight/2));
        for(int i = 0; i < rowsOfOptions; i++) {
            colourIndexForeground(textG, i+scroll);
            textG.putString(boxStartX, boxStartY+i, options.get(i+scroll).text);
        }
        overflow = options.size() > boxHeight+scroll;
        if(overflow) {
            textG.setForegroundColor(TextColor.ANSI.WHITE_BRIGHT).putString(boxLength/2-1, boxStartY+boxHeight
                    , "+++++");
        }
    }

    protected void displayExtra(TextGraphics textG) {
        flushBox(textG, (short)window.getTerminalSize().getColumns(), (short)(window.getTerminalSize().getRows()-(boxHeight+2)), (short)0,
                (short)(boxHeight+2),
                backColour);
        textG.setForegroundColor(TextColor.ANSI.WHITE).setBackgroundColor(TextColor.ANSI.BLACK);
        if(tooltipsEnabled && currentTooltip != null && !currentTooltip.isBlank()) {
            textG.putString(0, boxHeight+2, TextUtil.translate(currentTooltip));
        }
    }

    private void colourIndexForeground(TextGraphics textG, int optionIndex) {
        MenuOption option = options.get(optionIndex);
        boolean optionEnabled = option.isEnabledAndMeetsPrerequisite(this);
        if(optionIndex == cursorIndex) {
            textG.setForegroundColor(optionEnabled ? option.customSelectColour : TextColor.ANSI.RED);
        } else {
            textG.setForegroundColor(optionEnabled ? option.customColour : TextColor.ANSI.BLACK_BRIGHT);
        }
    }

    public void disableTyping() {
        typing = false;
    }

    protected void doEnterKeyThings() {
        if(options.isEmpty()) {return;} //No saved worlds to load, for one.
        MenuOption option = options.get(cursorIndex);
        if(option.isEnabledAndMeetsPrerequisite(this)) {
            option.action.onTrigger(options.get(cursorIndex), game, window, this);
            audioMan.queueSound("menu_enter.wav", AudioType.MENU);
        } else {audioMan.queueSound("invalid2.wav", AudioType.MENU);}

    }

    protected void doCancelKeyThings() {
        game.currentScreen = returnScreen;
    }

    @Override
    public void handleInput() throws IOException {
        super.handleInput();
        if(keyStroke != null) {
            KeyList keys = game.getSettings().keys;
            if(keyStroke.getCharacter() != null) {
                if(keyStroke.getCharacter() == keys.auxEnter && !typing) {
                    keyStroke = new KeyStroke(KeyType.Enter); //Must modify the input, or it will input whatever is bound to auxEnter into the field.
                    //We don't need to call doEnterKeyThings() as a later check for ENTER will do so if relevant.
                } else if(keyStroke.getCharacter() == keys.auxCancel && !typing) {
                    doCancelKeyThings();
                } else if(keyStroke.getCharacter() == keys.southKey && !typing) {
                    navDown();
                } else if(keyStroke.getCharacter() == keys.eastKey && !typing) {
                    navDown();
                } else if(keyStroke.getCharacter() == keys.northKey && !typing) {
                    navUp();
                } else if(keyStroke.getCharacter() == keys.westKey && !typing) {
                    navUp();
                }
            }
            if(keyStroke.getKeyType() == KeyType.ArrowDown) {
                navDown();
            } else if(keyStroke.getKeyType() == KeyType.ArrowUp) {
                navUp();
            } else if(keyStroke.getKeyType() == KeyType.ArrowLeft) {
                navUp();
            } else if(keyStroke.getKeyType() == KeyType.ArrowRight) {
                navDown();
            } else if(keyStroke.getKeyType() == KeyType.Enter) {
                doEnterKeyThings();
            } else if(keyStroke.getKeyType() == KeyType.Escape && returnScreen != null) {
                doCancelKeyThings();
            }
        }
    }

    protected void navUp() {
        navThings();
        cursorIndex--;
        if(cursorIndex < 0) {
            cursorIndex = Math.max(0, options.size()-1);
        }
        postNavThings();
    }

    protected void navDown() {
        navThings();
        cursorIndex++;
        if(cursorIndex >= options.size()) {
            cursorIndex = 0;
        }
        postNavThings();
    }

    protected void navThings() {
        disableTyping();
        previousCursorIndex = cursorIndex;
        audioMan.queueSound("menu_navigate.wav", AudioType.MENU);
    }

    protected void postNavThings() {
        if(options != null && !options.isEmpty()) {
            currentTooltip = options.get(cursorIndex).tooltip;
        }
    }

    /**
     * Write a new value for the given MenuOption configuration. This method automatically decides the appropriate index according to scroll and
     * the list index of the passed MenuOption. The value will appear at the end of the screen; its colour is set to BLACK_BRIGHT if locked,
     * otherwise WHITE_BRIGHT. This method also automatically draws dots connecting the key and value.
     * @param toWrite The translated value of the option's current setting.
     * @param key The translation key of the option to write for, used in determining the row to write on.
     * @return If the written value could be displayed. -1 for too low or doesn't exist. 1 for too high. 0 for success.
     */
    protected byte writeNewValue(TextGraphics textG, MenuOption key, String toWrite) {
        int indexOfOption = options.indexOf(key);
        int displayedIndex = indexOfOption-scroll+boxStartY;
        if(displayedIndex > boxHeight) {
            return 1;
        } else if(displayedIndex < boxStartY) {
            return -1;
        } else {
            int toWriteLength = toWrite.length();
            int keyLength = TextUtil.translate(key.text).length();
            textG.setForegroundColor(key.isEnabledAndMeetsPrerequisite(this) ? TextColor.ANSI.WHITE_BRIGHT : TextColor.ANSI.BLACK_BRIGHT);
            textG.putString(boxStartX+boxLength-toWriteLength, displayedIndex, toWrite);
            if(!toWrite.isBlank()) {
                fillBlankSpaceInIndexWithDots(textG, indexOfOption, keyLength, toWriteLength);
            }
            return 0;
        }
    }

    /**
     * Given the list index of a MenuOption, fills the blank space on the line of that MenuOption displayed, with dots. Recommended to be called
     * *after*
     * values have been written.
     * @param textG       The TextGraphics used to write.
     * @param index       The list index of the MenuOption.
     * @param keyLength   The length of the translation for that MenuOption.
     * @param valueLength The length of the translation for the value of that MenuOption.
     */
    protected void fillBlankSpaceInIndexWithDots(TextGraphics textG, int index, int keyLength, int valueLength) {
        int yToDrawAt = index-scroll+boxStartY;
        int repetitions = boxLength-(valueLength+keyLength)-2;
        if(repetitions < 0) {return;} //Game would crash if dots repeat negative times, obviously.
        TextColor colour = yToDrawAt%2 == 0 ? TextColor.ANSI.WHITE : TextColor.ANSI.BLACK_BRIGHT;
        textG.setForegroundColor(colour).putString(boxStartX+keyLength+1, yToDrawAt, ".".repeat(repetitions));
    }

    protected void rt() {
        game.currentScreen = returnScreen;
    }

    public static class MenuOption {
        public String textKey;
        public String text;
        public String tooltip;
        public final MenuOptionTrigger action;
        private boolean enabled = true;
        public final TextColor customColour;
        public final TextColor customSelectColour;
        String prerequisite = null;
        MenuOptionPrerequisite prerequisiteCondition = null;

        public MenuOption(String translationKey, MenuOptionTrigger action) {
            this.textKey = translationKey;
            this.text = TextUtil.translate(translationKey);
            this.tooltip = getTooltip();
            this.action = action;
            this.customColour = DISTINGUISHABLE_WHITE;
            this.customSelectColour = TextColor.ANSI.WHITE_BRIGHT;
        }

        public MenuOption(String translationKey, MenuOptionTrigger action, TextColor customColour,
                          TextColor customSelectColour) {
            this.textKey = translationKey;
            this.text = TextUtil.translate(translationKey);
            this.tooltip = getTooltip();
            this.action = action;
            this.customColour = customColour;
            this.customSelectColour = customSelectColour;
        }

        public MenuOption(String translationKey, MenuOptionTrigger action, String prerequisite, MenuOptionPrerequisite condition) {
            this(translationKey, action);
            this.prerequisite = prerequisite;
            this.prerequisiteCondition = condition;
        }

        public MenuOption(String translationKey, MenuOptionTrigger action, TextColor customColour,
                          TextColor customSelectColour,
                          String prerequisite, MenuOptionPrerequisite condition) {
            this(translationKey, action, customColour, customSelectColour);
            this.prerequisite = prerequisite;
            this.prerequisiteCondition = condition;
        }

        public void toggleEnabled() {enabled = !enabled;}

        public boolean isEnabled() {return enabled;}

        public void setEnabled(boolean enabled) {this.enabled = enabled;}

        protected String getTooltip() {
            String tooltipKey = textKey+".desc";
            String translationAttempt = TextUtil.translate(tooltipKey);
            return translationAttempt.equals(tooltipKey) ? "" : translationAttempt;
        }

        public boolean isEnabledAndMeetsPrerequisite(MenuScreen parentScreen) {
            if(prerequisite == null) {
                return isEnabled();
            }
            for(MenuOption op : parentScreen.options) {
                if(op.textKey.equals(prerequisite)) {
                    return isEnabled() && op.isEnabled() && prerequisiteCondition.isMet(parentScreen, this, op);
                }
            }
            return false;
        }
    }
}
