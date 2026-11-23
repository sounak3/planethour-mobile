/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.sounaks.mobile.planethour;

import com.j2mearmyknife.image.sources.SmartImage;
import com.j2mearmyknife.image.transformations.ImageTransformationRotate;
import com.j2mearmyknife.utils.ImageHelpers;
import java.util.Calendar;
import java.util.Random;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.GameCanvas;
import javax.microedition.lcdui.game.Sprite;

/**
 * @author Sounak Choudhury
 */
public class MainScreen extends GameCanvas implements Runnable
{
    public static final int WALLPAPER = 1; // type wallpaper without text
    public static final int WALLPAPER_WITH_TEXT = 2; // type wallpaper with text
    public static final int HINDU_PLANETS = 4; // type tiled with planet image
    public static final int HINDU_PLANETS_TEXT = 8; // type tiled with glyph image
    public static final int LIST = 16; // type tiled with glyph image
    private static boolean debug=false;
    private final int fontColor = 0xffccddff;
    private final int backColor = 0xff000000;
    private final int TOUCH_SIZE = 37;
    private Font font;
    protected volatile boolean ANIMATED=false;
    protected volatile boolean isPainting=false;
    private volatile int MODE=4;
    private volatile Graphics myGraphics, backGraph;
    protected boolean appStart=true;
    private Image SCREEN[], mutableStarsImage, helpImage, planetHelpImage, keypadImage;
    private int fullScreenPanesCounter=0;
    private int codeCache=0;
    private int modeBuff=1;
    private int fontHeight;
    private int currKey=0;
    private int mInt=0;
    private int panelColor=0, panelFontColor=0;
    private int lastX, lastY;
    private int hLoc, vLoc;
    private boolean PAUSE=false;
    private boolean fullScreen = true;
    private boolean exitTrigger=false;
    private boolean dayAlertTrigger=false;
    private boolean hourAlertTrigger=false;
    private boolean nextAlertTrigger=false;
    private boolean helpMode=false;
    private boolean alertMode=false;
    private boolean settingsTrigger=false;
    private boolean timeFormTrigger=false;
    private boolean placesListTrigger=false;
    private boolean isScrolling=false;
    private boolean keypadIsShowing=false;
    private boolean keypadTrigger=false;
    private boolean splPlanetTextChangeTrigger=false;
    private boolean alterPress = false;
    private Calendar cal;
    private Thread thread;
    private Cell dayPlanetCell, hourPlanetCell, nextPlanetCell, tmpCell;
    private TextCell help, planetHelp, dayTextCell, hourTextCell, nextTextCell, splTextCell, keyCells[];
    private String placeName;
    private String bottomTexts[], topText;
    private Planet dayPlanet, hourPlanet, nextPlanet, hinduPlanet, tmpPlanet;
    private String errorMsg; // variable just for debugging

    /**
     * constructor
     */
    public MainScreen(String title, int imageMode, Calendar cal, boolean ani)
    {
        super(false);
        if(imageMode == 1 || imageMode == 2 || imageMode == 4 || imageMode == 8 || imageMode == 16) MODE = imageMode;
        else MODE = 8;
        if(MODE==LIST && ani)
        {
            ANIMATED=true;
            PAUSE=true;
        }
        else if(ani)
        {
            ANIMATED=true;
        }
        this.cal=cal;
        try
        {
            super.setTitle(title);
        }
        catch (Exception e)
        {
            if(debug) System.out.println("StartForm Constructor: "+e.getMessage());
        }
        fontHeight=this.getGraphics().getFont().getHeight();
        bottomTexts = new String[3];
//        currMinute=-1;
        font = Font.getDefaultFont();
        hLoc=0;
        vLoc=0;
        errorMsg = "nil";
    }

    protected void showNotify()
    {
        if(debug) System.out.println("showNotify(): begin...");
        if(ANIMATED)
        {
            PAUSE=false;
            if(thread!=null)
            {
                if(debug) System.out.println("showNotify(): Notifying animation thread of mainScreen");
                synchronized(thread)
                {
                    thread.notify();
                }
            }
        }
    }

    protected void hideNotify()
    {
        if(debug) System.out.println("hideNotify(): begin...");
        if(ANIMATED)
        {
            if(debug) System.out.println("hideNotify(): Pausing animation of mainScreen");
            PAUSE=true;
        }
    }

    protected void startStopAnimation()
    {
        if(debug) System.out.println("ANIMATED="+ANIMATED+", !exitTrigger="+!exitTrigger+", MODE!=LIST="+(MODE!=LIST)+", thread==null="+(thread==null));
        if(ANIMATED && !exitTrigger && MODE!=LIST && thread==null)
        {
            thread = new Thread(this, "AnimRun");
            thread.start();
            if(debug) System.out.println("Game loop start trigger");
        }
        else
        {
            if(debug) System.out.println("Game loop stop trigger");
            if(PAUSE)
            {
                PAUSE=false;
            }
            if(thread != null)
            {
                synchronized(thread)
                {
                    thread.notify();
                }
                ANIMATED = false;
                try {
                    thread.join();
                } catch (InterruptedException ex) {
                    System.out.println("startStopAnimation(): InterruptedException occurred!");
                    thread.interrupt();
                } finally {
                    if(thread.isAlive()) System.out.println("Still alive!");
                    thread = null;
                }
            }
        }
    }

    protected Image getMutableImage() // this method is only called during PlanetTime.updateMainScreen and it NULLifies the myGraphics
    {
        if(ANIMATED) hideNotify(); // since getMutableImage is tiggerred while updating mainscreen, so animation needs to be paused
        if(myGraphics!=null) fontHeight=myGraphics.getFont().getHeight();
        else if(fontHeight==0) fontHeight=10;
        while(isPainting)
        {
            Thread.yield();
        }
        myGraphics=null; // useful when screen size is changed
        keypadImage=null; // useful when screen size is changed and keypad needs to be re-created
        return Image.createImage(this.getWidth(), this.getHeight());
    }

    protected Image getHelpImage()
    {
        if(helpImage==null) // || this.getWidth()!=help.WIDTH || this.getHeight()!=help.HEIGHT)
        {
            int canvasWidth = this.getWidth();
            int canvasHeight = this.getHeight()-2*fontHeight;
            String helpHeading = " Shortcuts:";
            String helpText = " =============== \n In touch screen you can swap downwards to get on screen keyboard. Keys:\n LEFT=Reduce text size \n RIGHT=Increase text size \n UP=Text scroll up \n DOWN=Text scroll down \n 1 = About day planet \n 2 = About hour planet \n 3 = About next/hindu planet \n 4 = Change date \n 5 = Toggle animation \n 6 = Change place \n 7 = Toggle text \n 8 = Toggle hindu planet \n 9 = Switch to list mode \n * = Help screen \n # = Settings \n 0 = Exit";
            help = new TextCell(0, 0, canvasWidth, canvasHeight, 1, 0, font, helpHeading, helpText, fontColor);
            help.setAnchor(Graphics.TOP | Graphics.LEFT);
            helpImage= createHelpImage(canvasWidth, canvasHeight, backColor);
        }
        return helpImage;
    }

    protected Image getPlanetHelpImage(Planet planet)
    {
        if(tmpPlanet==null || !tmpPlanet.equals(planet)) // || this.getWidth()!=planetHelp.WIDTH || this.getHeight()!=planetHelp.HEIGHT)
        {
            tmpPlanet=planet;
            int canvasWidth = this.getWidth();
            int canvasHeight = this.getHeight()-2*fontHeight;
            String helpHeading = tmpPlanet.getName();
            String helpText = Planet.getProperty(helpHeading);
            helpHeading = helpHeading.equalsIgnoreCase("yamag")?"Yamakantaka":helpHeading;
            planetHelp = new TextCell(0, 0, canvasWidth, canvasHeight, 1, 0, font, helpHeading, "=============== \n"+helpText, fontColor);
            planetHelp.setAnchor(Graphics.TOP | Graphics.LEFT);
            planetHelpImage= createPlanetHelpImage(canvasWidth, canvasHeight, backColor);
        }
        return planetHelpImage;
    }

    public void setImageMode(int mode)
    {
        if(mode==LIST && MODE!=LIST) modeBuff=MODE;
        MODE = mode;
        if(ANIMATED && !appStart)
        {
            if(debug) System.out.println("setImageMode(): Stuck here=1");
            showNotify();
        } // since setImageMode is called after getMutableImage while PlanetTime.updateMainScreen. this re-runs anim paused during getMutableImage
        else if(ANIMATED && appStart)
        {
            if(debug) System.out.println("setImageMode(): Stuck here=2");
            if(MODE!=LIST) appStart=false;
            startStopAnimation();
        }
        else
        {
            if(debug) System.out.println("setImageMode(): Stuck here=3");
            paintStill();
        }
        //else if(ANIMATED && MODE==16) ANIMATED=false;
    }

    public void setLastImageMode(int mode)
    {
        if(mode==LIST) modeBuff=1;
        else modeBuff=mode;
    }

    public int getImageMode()
    {
        return MODE;
    }

    public int getLastImageMode()
    {
        return modeBuff;
    }

    public boolean getExitTrigger()
    {
        return exitTrigger;
    }

    public void exit()
    {
        ANIMATED=false;
        startStopAnimation();
    }

    public boolean getDayAlertTrigger()
    {
        if(dayAlertTrigger && !fullScreen)
        {
            dayAlertTrigger=false;
            if(!fullScreen) alertMode = false;
            return true;
        }
        else
            return false;
    }

    public boolean getHourAlertTrigger()
    {
        if(hourAlertTrigger && !fullScreen)
        {
            hourAlertTrigger=false;
            if(!fullScreen) alertMode = false;
            return true;
        }
        else
            return false;
    }

    public boolean getNextAlertTrigger()
    {
        if(nextAlertTrigger && !fullScreen)
        {
            nextAlertTrigger=false;
            if(!fullScreen) alertMode = false;
            return true;
        }
        else
            return false;
    }

    public boolean getHelpAlertTrigger()
    {
        if(helpMode && !fullScreen)
        {
            helpMode=false;
            if(!fullScreen) alertMode = false;
            return true;
        }
        else
            return false;
    }

    public boolean getSettingsTrigger()
    {
        if(settingsTrigger)
        {
            settingsTrigger=false;
            return true;
        }
        else
            return false;
    }

    public boolean getTimeFormTrigger()
    {
        if(timeFormTrigger)
        {
            timeFormTrigger=false;
            return true;
        }
        else
            return false;
    }

    public boolean getPlacesListTrigger()
    {
        if(placesListTrigger)
        {
            placesListTrigger=false;
            return true;
        }
        else
            return false;
    }

    public boolean isFullScreen()
    {
        return fullScreen;
    }
    
    private void cycleTexts()
    {
        mInt = cal.get(Calendar.SECOND)%9;
        // the below code serves the purpose of "how long the full screen panels will be shown"
        // fullScreenPanesCounter is set to mInt-1 from a keyPressed or mouseReleased
        // mInt continue to change from 0 to 9, and when reaches == fullScreenPanesCounter...
        // sets the fullScreenPanesCounter to zero, thus hiding the panes
        if(fullScreenPanesCounter==mInt) fullScreenPanesCounter=0;
    }

    private String getTopText()
    {
        if(topText==null) topText=placeName+", "+Planet.getFormattedTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false)+" Hrs.";
        return topText;
    }

    private int getPanelColor()
    {
        if(panelColor==0) panelColor = randomColor();
        return panelColor;
    }

    private int getPanelFontColor()
    {
        if(panelColor==0)
            panelColor = randomColor();
        if(panelFontColor==0)
        {
            if(panelColor>125) panelFontColor=10;
            else panelFontColor=250;
        }
        return panelFontColor;
    }

    private String getBottomText()
    {
        if(bottomTexts[0]==null) bottomTexts[0]="Press * for Help";
        if(bottomTexts[1]==null) bottomTexts[1]=Planet.getDayName(cal.get(Calendar.DAY_OF_WEEK), true);
        if(bottomTexts[2]==null) bottomTexts[2]=Planet.getFormattedDate(cal.get(Calendar.DATE), cal.get(Calendar.MONTH), cal.get(Calendar.YEAR));
        switch(mInt)
        {
            case 0:
            case 1:
            case 2:
                return bottomTexts[0];
            case 3:
            case 4:
            case 5:
                return bottomTexts[1];
            case 6:
            case 7:
            case 8:
                return bottomTexts[2];
            default:
                return bottomTexts[0];
        }
    }

    private int getIntFrom0to8()
    {
        Random rr = new Random();
        return rr.nextInt(9);
    }

    public void setFullScreen(boolean fs)
    {
        fullScreen = fs;
        setFullScreenMode(fs);
    }

    public void setScreen(Image s1[])
    {
        this.SCREEN=s1;
    }

    public void toggleSpecialPlanet()
    {
        if(MODE == WALLPAPER) MODE = HINDU_PLANETS;
        else if(MODE == HINDU_PLANETS) MODE = WALLPAPER;
        else if(MODE == WALLPAPER_WITH_TEXT)  MODE = HINDU_PLANETS_TEXT;
        else if(MODE == HINDU_PLANETS_TEXT) MODE = WALLPAPER_WITH_TEXT;
    }

    public void toggleText()
    {
        if(MODE == WALLPAPER_WITH_TEXT) MODE = WALLPAPER;
        else if(MODE == HINDU_PLANETS_TEXT) MODE = HINDU_PLANETS;
        else if(MODE == WALLPAPER) MODE = WALLPAPER_WITH_TEXT;
        else if(MODE == HINDU_PLANETS) MODE = HINDU_PLANETS_TEXT;
    }

    private void hideAllScreenAlerts()
    {
        dayAlertTrigger=false;
        hourAlertTrigger=false;
        nextAlertTrigger=false;
        helpMode=false;
        alertMode=false;
    }

    /**
     * Called when a key is pressed.
     */
    protected void keyPressed(int keyCode)
    {
        int action = getGameAction(keyCode);
        if(keyCode >= KEY_NUM0 && keyCode <= KEY_NUM9 || keyCode == KEY_POUND || keyCode == KEY_STAR)
            keypadIsShowing=false;
        codeCache = keyCode;
        if(action == FIRE && keyCode!=KEY_NUM5)
        {
            if(keypadIsShowing)
            {
                keyPressed(getKeyForNum(currKey));
            }
            else
            {
                hideAllScreenAlerts();
            }
        }
        else if(action == UP && keyCode!=KEY_NUM2)
        {
            if(keypadIsShowing)
            {
                currKey -= 3;
                if(currKey < 0) currKey = 12 + currKey;
            }
            else processScreenScrollUp();
        }
        else if(action == DOWN && keyCode!=KEY_NUM8)
        {
            if(keypadIsShowing)
            {
                currKey += 3;
                if(currKey > 11) currKey = currKey - 12;
            }
            else processScreenScrollDown();
        }
        else if(action == LEFT && keyCode!=KEY_NUM4)
        {
            if(keypadIsShowing)
            {
                currKey -= 1;
                if(currKey < 0) currKey = 11;
            }
            else helpScreenFontSizeDown();
        }
        else if(action == RIGHT && keyCode!=KEY_NUM6)
        {
            if(keypadIsShowing)
            {
                currKey += 1;
                if(currKey > 11) currKey = 0;
            }
            else helpScreenFontSizeUp();
        }
        else if(alertMode)
        {
            hideAllScreenAlerts();
        }
        else if(keyCode == KEY_NUM1 && !helpMode && !hourAlertTrigger && !nextAlertTrigger)
        {
            dayAlertTrigger=true;
            alertMode=true;
        }
        else if(keyCode == KEY_NUM2 && !helpMode && !dayAlertTrigger && !nextAlertTrigger)
        {
            hourAlertTrigger=true;
            alertMode=true;
        }
        else if(keyCode == KEY_NUM3 && !hourAlertTrigger && !dayAlertTrigger && !helpMode)
        {
            nextAlertTrigger=true;
            alertMode=true;
        }
        else if(keyCode == KEY_NUM4 && !helpMode && !dayAlertTrigger && !hourAlertTrigger && !nextAlertTrigger)
        {
            timeFormTrigger=true;
        }
        else if(keyCode == KEY_NUM5)
        {
            if(debug) System.out.println("............................................5 pressed.......................................");
            ANIMATED=!ANIMATED;
            startStopAnimation();
        }
        else if(keyCode == KEY_NUM6 && !helpMode && !dayAlertTrigger && !hourAlertTrigger && !nextAlertTrigger)
        {
            placesListTrigger=true;
        }
        else if(keyCode == KEY_STAR && !dayAlertTrigger && !hourAlertTrigger && !nextAlertTrigger)
        {
            helpMode=true;
            alertMode=true;
        }
        else if(keyCode == KEY_POUND && !helpMode && !dayAlertTrigger && !hourAlertTrigger && !nextAlertTrigger)
        {
            settingsTrigger=true;
        }
        else if(keyCode == KEY_NUM7 && !helpMode && !dayAlertTrigger && !hourAlertTrigger && !nextAlertTrigger)
        {
            toggleText();
        }
        else if(keyCode == KEY_NUM8 && !helpMode && !dayAlertTrigger && !hourAlertTrigger && !nextAlertTrigger)
        {
            toggleSpecialPlanet();
        }
        else if(keyCode == KEY_NUM9 && !helpMode && !dayAlertTrigger && !hourAlertTrigger && !nextAlertTrigger)
        {
            setImageMode(LIST);
        }
        else if(keyCode == KEY_NUM0)
        {
            exitTrigger = true;
        }
        if(MODE!=16 && !ANIMATED) paintStill(); // either run() updates the interface continuously OR paintStill() updates the interface on keypress
        if(fullScreenPanesCounter == 0 && action != LEFT && action != RIGHT)
        {
            if(mInt==0) fullScreenPanesCounter=8;
            else  fullScreenPanesCounter=mInt-1;
        }
    }

    /**
     * Called when a key is released.
     */
    protected void keyReleased(int keyCode)
    {
        isScrolling = false;
    }

    /**
     * Called when a key is repeated (held down).
     */
    protected void keyRepeated(int keyCode)
    {
        int action = getGameAction(keyCode);
        if(debug) System.out.println("Key repeated: "+keyCode);
        if(action == DOWN && keyCode!=KEY_NUM8)
        {
            if(keypadIsShowing)
            {
                currKey += 3;
                if(currKey > 11) currKey = currKey - 12;
            }
            else
            {
                isScrolling = true;
                processScreenScrollDown();
            }
        }
    }

    private void helpScreenFontSizeUp()
    {
        if(!isShown()) return;
        if(helpMode)
        {
            help.changeFontSize(1);
            helpImage = createHelpImage(this.getWidth(), this.getHeight()-2*fontHeight, backColor);
        }
        else if(dayAlertTrigger || hourAlertTrigger || nextAlertTrigger)
        {
            planetHelp.changeFontSize(1);
            planetHelpImage = createPlanetHelpImage(this.getWidth(), this.getHeight()-2*fontHeight, backColor);
        }
        else
        {
            dayTextCell.changeFontSize(1);
            hourTextCell.changeFontSize(1);
            nextTextCell.changeFontSize(1);
            splTextCell.changeFontSize(1);
        }
    }

    private void helpScreenFontSizeDown()
    {
        if(!isShown()) return;
        if(helpMode)
        {
            help.changeFontSize(-1);
            helpImage = createHelpImage(this.getWidth(), this.getHeight()-2*fontHeight, backColor);
        }
        else if(dayAlertTrigger || hourAlertTrigger || nextAlertTrigger)
        {
            planetHelp.changeFontSize(-1);
            planetHelpImage = createPlanetHelpImage(this.getWidth(), this.getHeight()-2*fontHeight, backColor);
        }
        else
        {
            dayTextCell.changeFontSize(-1);
            hourTextCell.changeFontSize(-1);
            nextTextCell.changeFontSize(-1);
            splTextCell.changeFontSize(-1);
        }
    }

    private void processScreenScrollUp()
    {
        if(helpMode)
        {
            help.scrollUpOneLine();
            helpImage = createHelpImage(this.getWidth(), this.getHeight()-2*fontHeight, backColor);
        }
        else if(dayAlertTrigger || hourAlertTrigger || nextAlertTrigger)
        {
            planetHelp.scrollUpOneLine();
            planetHelpImage = createPlanetHelpImage(this.getWidth(), this.getHeight()-2*fontHeight, backColor);
        }
    }

    private void processScreenScrollDown()
    {
        if(helpMode)
        {
            help.scrollDownOneLine();
            helpImage = createHelpImage(this.getWidth(), this.getHeight()-2*fontHeight, backColor);
        }
        else if(dayAlertTrigger || hourAlertTrigger || nextAlertTrigger)
        {
            planetHelp.scrollDownOneLine();
            planetHelpImage = createPlanetHelpImage(this.getWidth(), this.getHeight()-2*fontHeight, backColor);
        }
        else if(!alertMode && isScrolling) keypadTrigger=true;
    }

    /**
     * Called when the pointer is dragged.
     */
    protected void pointerDragged(int x, int y)
    {
        isScrolling=true;
        int deltaHorizontal = lastX - x;
        int deltaVertical = lastY - y;
        hLoc -= deltaHorizontal;
        vLoc -= deltaVertical;
        lastX = x;
        lastY = y;
        if(vLoc > TOUCH_SIZE)
        {
            if(debug) System.out.println("Processing screen scroll down..............");
            vLoc = 0;
            processScreenScrollDown();
        }
        else if(vLoc < (-1*TOUCH_SIZE))
        {
            vLoc = 0;
            processScreenScrollUp();
        }
        else if(hLoc > TOUCH_SIZE)
        {
            hLoc = 0;
            helpScreenFontSizeUp();
        }
        else if(hLoc < (-1*TOUCH_SIZE))
        {
            hLoc = 0;
            helpScreenFontSizeDown();
        }
        if(debug) System.out.println("hLoc = "+hLoc+", lastX = "+lastX);
        if(debug) System.out.println("vLoc = "+vLoc+", lastY = "+lastY);
    }

    /**
     * Called when the pointer is pressed.
     */
    protected void pointerPressed(int x, int y)
    {
        lastX=x;
        lastY=y;
        alterPress = !alterPress;
        if(debug) System.out.println("Processing screen press event..............");
        if(!isScrolling)
        {
            if(alertMode && !keypadIsShowing && !alterPress)
            {
                alertMode=false;
                pointerReleased(x, y);
            }
            else if(!alertMode && !keypadIsShowing)
            {
                if(hasPoint(x, y, dayPlanetCell)) dayAlertTrigger=true;
                else if(hasPoint(x, y, hourPlanetCell)) hourAlertTrigger=true;
                else if(hasPoint(x, y, nextPlanetCell)) nextAlertTrigger=true;
                else if(hasPoint(x, y, tmpCell) && fullScreen && fullScreenPanesCounter>0) helpMode=true;
                if(dayAlertTrigger || hourAlertTrigger || nextAlertTrigger || helpMode)
                {
                    alterPress  = !alterPress;
                    alertMode=true;
                }
            }
            else if(!alertMode && keypadIsShowing)
            {
                keypadIsShowing=false;
                for(int i=0; i<keyCells.length; i++)
                {
                    if(hasPoint(x, y, keyCells[i])) keyPressed(getKeyForNum(i));
                }
            }
            else if(alertMode && keypadIsShowing) // this should never happen as keyboard and alert cannot be on at the same time. However, an exception may occur.
            {
                keypadIsShowing=false;
                hideAllScreenAlerts();
            }
        }
        if(fullScreenPanesCounter==0 && !keypadIsShowing)
        {
            if(mInt==0) fullScreenPanesCounter=8;
            else  fullScreenPanesCounter=mInt-1;
        }
        vLoc = 0;
        hLoc = 0;
    }

    /**
     * Called when the pointer is released.
     */
    protected void pointerReleased(int x, int y)
    {
        if(!alertMode && !isScrolling && !keypadIsShowing)
        {
            keypadIsShowing=false;
            hideAllScreenAlerts();
        }
        else
        {
            isScrolling = false;
        }
    }

    private boolean hasPoint(int x, int y, Cell cell)
    {
        if(x >= cell.X && x <= (cell.X+cell.WIDTH) && y >= cell.Y && y <= (cell.Y+cell.HEIGHT))
            return true;
        else
            return false;
    }

    private synchronized void paintStarField(int width, int height)
    {
        if(mutableStarsImage==null || mutableStarsImage.getWidth()!= width || mutableStarsImage.getHeight()!=height)
        {
            Image starField = Planet.getImageStar();
            mutableStarsImage = Image.createImage(width, height);
            double ww = (double)mutableStarsImage.getWidth() / (double)starField.getWidth();
            double hh = (double)mutableStarsImage.getHeight() / (double)starField.getHeight();
            backGraph = mutableStarsImage.getGraphics();
            for(int i1 = 0; i1 < (int)Math.ceil(hh); i1++)
            {
                for(int j1 = 0; j1 < (int)Math.ceil(ww); j1++)
                    backGraph.drawImage(starField, j1 * starField.getWidth(), i1 * starField.getHeight(), Graphics.TOP|Graphics.LEFT);
            }
        }
    }

    private synchronized void paintScreens()
    {
        switch(MODE)
        {
            case WALLPAPER:
                myGraphics.drawImage(SCREEN[0], 0, 0, Graphics.TOP | Graphics.LEFT);
                break;
            case WALLPAPER_WITH_TEXT:
                myGraphics.drawImage(SCREEN[0], 0, 0, Graphics.TOP | Graphics.LEFT);
                dayTextCell.drawCell(myGraphics);
                hourTextCell.drawCell(myGraphics);
                nextTextCell.drawCell(myGraphics);
                break;
            case HINDU_PLANETS:
                myGraphics.drawImage(SCREEN[1], 0, 0, Graphics.TOP | Graphics.LEFT);
                break;
            case HINDU_PLANETS_TEXT:
                if(debug) System.out.println("myGraphics==null: "+(myGraphics==null)+", SCREEN[1]==null: "+(SCREEN[1]==null));
                myGraphics.drawImage(SCREEN[1], 0, 0, Graphics.TOP | Graphics.LEFT);
                dayTextCell.drawCell(myGraphics);
                hourTextCell.drawCell(myGraphics);
                splTextCell.drawCell(myGraphics);
                break;
            case LIST:
                break;
        }
    }

    private synchronized void paintPanes()
    {
            myGraphics.setColor(getPanelColor());
            myGraphics.fillRect(0, 0, this.getWidth(), fontHeight);
            myGraphics.fillRect(0, this.getHeight()-fontHeight, this.getWidth(), fontHeight);
            myGraphics.setColor(255, 255, 255);
            myGraphics.drawLine(0, fontHeight, this.getWidth(), fontHeight);
            myGraphics.drawLine(0, this.getHeight()-fontHeight, this.getWidth(), this.getHeight()-fontHeight);
            myGraphics.setColor(0, 0, 0);
    }

    private synchronized void paintFullScreenPanes()
    {
        if(fullScreenPanesCounter>0 && fullScreen)
        {
            if(debug) System.out.println(fullScreenPanesCounter);
            paintPanes();
            myGraphics.setColor(getPanelFontColor());
            myGraphics.drawString(getTopText(), this.getWidth()/2, 0, Graphics.TOP | Graphics.HCENTER);
            myGraphics.drawString(getBottomText() , this.getWidth()/2, this.getHeight(), Graphics.BOTTOM | Graphics.HCENTER);
        }
    }

    private synchronized void paintHelpScreen()
    {
        myGraphics.drawImage(getHelpImage(), 0, fullScreen?fontHeight:0, Graphics.TOP | Graphics.LEFT);
        if(fullScreen)
        {
            paintPanes();
            myGraphics.setColor(getPanelFontColor());
            myGraphics.drawString("Help", this.getWidth()/2, 0, Graphics.TOP | Graphics.HCENTER);
            drawArrows(help.canScrollUp(), help.canScrollDown());
        }
    }

    private synchronized void paintPlanetHelpScreen(Planet planet)
    {
        myGraphics.drawImage(getPlanetHelpImage(planet), 0, fullScreen?fontHeight:0, Graphics.TOP | Graphics.LEFT);
        if(fullScreen)
        {
            paintPanes();
            myGraphics.setColor(getPanelFontColor());
            myGraphics.drawString("Planet Help", this.getWidth()/2, 0, Graphics.TOP | Graphics.HCENTER);
            drawArrows(planetHelp.canScrollUp(), planetHelp.canScrollDown());
        }
    }

    private int randomColor()
    {
        int rang[] = new int[]{0x77,0x88,0x99,0xAA,0xBB,0xCC,0xDD,0xEE,0xFF};
        Random rr = new Random();
        int red=rang[rr.nextInt(9)];
        int green=rang[mInt];
        int blue=rang[(int)(System.currentTimeMillis()%9)];
        return (red << 16 | green << 8 | blue);
    }

    private void drawArrows(boolean up, boolean down)
    {
        int col = myGraphics.getColor();
        myGraphics.setColor(255-col);
        int x1, y1, x2, y2, x3, y3;
        x1 = (this.getWidth()-fontHeight)/2;
        y1 = y3 = this.getHeight()-fontHeight/2-1;
        x3 = (this.getWidth()+fontHeight)/2;
        x2 = this.getWidth()/2;
        if(up && down)
        {
            y2 = this.getHeight()-fontHeight;
            myGraphics.fillTriangle(x1, y1, x2, y2, x3, y3);
            y2 = this.getHeight();
            y1 = y3 = this.getHeight() - fontHeight/2+1;
            myGraphics.fillTriangle(x1, y1, x2, y2, x3, y3);
        }
        else if(up)
        {
            y2 = this.getHeight()-fontHeight;
            myGraphics.fillTriangle(x1, y1, x2, y2, x3, y3);
        }
        else if(down)
        {
            y2 = this.getHeight();
            y1 = y3 = this.getHeight() - fontHeight/2+1;
            myGraphics.fillTriangle(x1, y1, x2, y2, x3, y3);
        }
        myGraphics.setColor(col);
    }

    public void paintStill()
    {
        if(debug) System.out.println("paintStill() is called!");
        if(!ANIMATED & !isPainting & !exitTrigger)
        {
            isPainting=true;
            if(myGraphics==null)
            {
                paintStarField(getWidth(), getHeight());
                myGraphics = getGraphics();
                if(fontHeight==10) fontHeight=myGraphics.getFont().getHeight();
            }
            myGraphics.drawImage(mutableStarsImage, 0, 0, Graphics.TOP | Graphics.LEFT);
            cycleTexts();
//            int defColor=myGraphics.getColor();
            if(helpMode && fullScreen) paintHelpScreen();
            else if(dayAlertTrigger && fullScreen) paintPlanetHelpScreen(dayPlanet);
            else if(hourAlertTrigger && fullScreen) paintPlanetHelpScreen(hourPlanet);
            else if(nextAlertTrigger && fullScreen)
            {
                if(MODE==HINDU_PLANETS || MODE==HINDU_PLANETS_TEXT) paintPlanetHelpScreen(hinduPlanet);
                else paintPlanetHelpScreen(nextPlanet);
            }
            else
            {
                if(tmpPlanet!=null)
                {
                    planetHelpImage=null;
                    planetHelp=null;
                    tmpPlanet=null;
                }
                paintScreens();
                paintFullScreenPanes();
            }
//            myGraphics.setColor(defColor);
            if(keypadTrigger || keypadIsShowing) paintKeypad();
            if(debug) displayError(codeCache);
            flushGraphics();
            isPainting=false;
        }
    }

    public void run()
    {
        if(debug) System.out.println("Run enterred..........................................................................................................................................................!");
        int w=getWidth();
        int h=getHeight();
        int starMotionChangeCounter=getIntFrom0to8();
        if(debug) System.out.println("run() loop: Motion direction = "+starMotionChangeCounter);
        while(!exitTrigger && ANIMATED && thread!=null)
        {
            if(debug) System.out.println("run() loop: myGraphics==null: "+(myGraphics==null));
            if(myGraphics==null)
            {
                if(debug) System.out.println("myGraphics is NULL!!!!");
                w=getWidth();
                h=getHeight();
                paintStarField(w, h);
                myGraphics = getGraphics();
                if(fontHeight==10) fontHeight=myGraphics.getFont().getHeight();
            }
            if(debug) System.out.println("run() loop: paintStarField() done.");
            if(exitTrigger || !ANIMATED || thread==null) break;
            // Painting work
//            int defColor = myGraphics.getColor();
            if(!isPainting && !exitTrigger)
            {
                isPainting=true;
                switch(starMotionChangeCounter)
                {
                    case 8:
                        backGraph.copyArea( 1, 0, w-1, h, 0, 1, Graphics.TOP | Graphics.LEFT );
                        backGraph.copyArea( 0, 0, 1, h, w-1, 0, Graphics.TOP | Graphics.LEFT );
                        backGraph.copyArea( 0, h-1, w, 1, 0, 0, Graphics.TOP | Graphics.LEFT );
                        break;
                    case 7:
                        backGraph.copyArea( 0, 0, w, h, 0, 1, Graphics.TOP | Graphics.LEFT );
                        backGraph.copyArea( 0, h-1, w, 1, 0, 0, Graphics.TOP | Graphics.LEFT );
                        break;
                    case 6:
                        backGraph.copyArea( 0, 0, w, h, 1, 1, Graphics.TOP | Graphics.LEFT );
                        backGraph.copyArea( w-1, 0, 1, h, 0, 0, Graphics.TOP | Graphics.LEFT );
                        backGraph.copyArea( 0, h-1, w, 1, 0, 0, Graphics.TOP | Graphics.LEFT );
                        break;
                    case 5:
                        backGraph.copyArea( 0, 0, w, h, 1, 0, Graphics.TOP | Graphics.LEFT );
                        backGraph.copyArea( w-1, 0, 1, h, 0, 0, Graphics.TOP | Graphics.LEFT );
                        break;
                    case 4:
                        backGraph.copyArea( 0, 1, w, h-1, 1, 0, Graphics.TOP | Graphics.LEFT );
                        backGraph.copyArea( w-1, 0, 1, h, 0, 0, Graphics.TOP | Graphics.LEFT );
                        backGraph.copyArea( 0, 0, w, 1, 0, h-1, Graphics.TOP | Graphics.LEFT );
                        break;
                    case 3:
                        backGraph.copyArea( 0, 1, w, h-1, 0, 0, Graphics.TOP | Graphics.LEFT );
                        backGraph.copyArea( 0, 0, w, 1, 0, h-1, Graphics.TOP | Graphics.LEFT );
                        break;
                    case 2:
                        backGraph.copyArea( 1, 1, w-1, h-1, 0, 0, Graphics.TOP | Graphics.LEFT );
                        backGraph.copyArea( 0, 0, 1, h, w-1, 0, Graphics.TOP | Graphics.LEFT );
                        backGraph.copyArea( 0, 0, w, 1, 0, h-1, Graphics.TOP | Graphics.LEFT );
                        break;
                    case 1:
                    case 0:
                        backGraph.copyArea( 1, 0, w-1, h, 0, 0, Graphics.TOP | Graphics.LEFT );
                        backGraph.copyArea( 0, 0, 1, h, w-1, 0, Graphics.TOP | Graphics.LEFT );
                        break;
                }
                myGraphics.drawImage(mutableStarsImage, 0, 0, Graphics.TOP | Graphics.LEFT);
                if(debug) System.out.println("run() loop: paintStarField() updated.");
                cycleTexts();
                if(helpMode && fullScreen) paintHelpScreen();
                else if(dayAlertTrigger && fullScreen) paintPlanetHelpScreen(dayPlanet);
                else if(hourAlertTrigger && fullScreen) paintPlanetHelpScreen(hourPlanet);
                else if(nextAlertTrigger && fullScreen)
                {
                    if(MODE==HINDU_PLANETS || MODE==HINDU_PLANETS_TEXT) paintPlanetHelpScreen(hinduPlanet);
                    else paintPlanetHelpScreen(nextPlanet);
                }
                else
                {
                    if(tmpPlanet!=null)
                    {
                        planetHelpImage=null;
                        planetHelp=null;
                        tmpPlanet=null;
                    }
                    paintScreens();
                    paintFullScreenPanes();
                }
//                myGraphics.setColor(defColor);
                if(debug) System.out.println("run() loop: paintScreens() done.");
                if(keypadTrigger || keypadIsShowing) paintKeypad();
                if(debug) displayError(codeCache);
                flushGraphics();
                if(debug) System.out.println("run() loop: flushGraphics() done.");
                isPainting=false;
            }
            // wait based on pause signal and sleep for animation
            if(exitTrigger || !ANIMATED || thread==null) break;
            try
            {
                if(thread!=null)
                {
                    synchronized(thread)
                    {
                        while(PAUSE) thread.wait();
                    }
                }
                Thread.sleep(70);
            }
            catch( InterruptedException e )
            {
                if(debug) System.out.println("run(): InterruptedException occurred!");
                if(ANIMATED)
                {
                    ANIMATED=false;
                    startStopAnimation();
                }
                thread.interrupt();
            }
            if(exitTrigger || !ANIMATED || thread==null) break;
        }
        if(debug) System.out.println("Animation Run finished!");
    }

    private synchronized Image createHelpImage(int canvasWidth, int canvasHeight, int backColor)
    {
        Image finalImage = Image.createImage(canvasWidth, canvasHeight);
        Graphics hg = finalImage.getGraphics();
        hg.setColor(backColor);
        hg.fillRect(0, 0, canvasWidth, canvasHeight);
        help.drawCell(hg);
        return ImageHelpers.makeTransparent(finalImage, backColor);
    }

    private synchronized Image createPlanetHelpImage(int canvasWidth, int canvasHeight, int backColor)
    {
        Image finalImage = Image.createImage(canvasWidth, canvasHeight);
        Graphics hg = finalImage.getGraphics();
        hg.setColor(backColor);
        hg.fillRect(0, 0, canvasWidth, canvasHeight);
        planetHelp.drawCell(hg);
        return ImageHelpers.makeTransparent(finalImage, backColor);
    }

    public synchronized Image[] createImageWithBackground(Image initImage, Planet dayPlanet, Planet hourPlanet, Planet nextPlanet, Planet specialPlanet, Calendar cal)
    {
        this.cal=cal;
        this.dayPlanet=dayPlanet;
        this.hourPlanet=hourPlanet;
        this.nextPlanet=nextPlanet;
        this.hinduPlanet=specialPlanet;
        topText = null;  // helps in resetting top text
        bottomTexts[0] = null;  // helps in resetting bottom text
        bottomTexts[1] = null;  // == do ==
        bottomTexts[2] = null;  // == do ==
        Image background = hourPlanet.isDay() ? Planet.getEarthSunImage() : Planet.getEarthMoonImage();
        if(debug) System.out.println("createImageWithBackground: Got earth-sun or earth-moon image");
        if(debug) errorMsg = "createImageWithBackground: Got earth-sun or earth-moon image";
        int canvasWidth = initImage.getWidth();
        int canvasHeight = initImage.getHeight();
        Image finalImage[] = new Image[2];
        finalImage[0] = Image.createImage(canvasWidth, canvasHeight);
        finalImage[1] = Image.createImage(canvasWidth, canvasHeight);
        boolean portrait = canvasWidth < canvasHeight;
        if(debug) System.out.println("createImageWithBackground: Image will be "+(portrait?"portrait":"landscape"));
        if(debug) System.out.println("createImageWithBackground: finalImage is "+(initImage.isMutable()?"Mutable":"Immutable"));
        if(debug) errorMsg = "createImageWithBackground: finalImage is "+(initImage.isMutable()?"Mutable":"Immutable");
        Graphics g0 = finalImage[0].getGraphics();
        Graphics g1 = finalImage[1].getGraphics();
        g0.setColor(backColor);
        g0.fillRect(0, 0, canvasWidth, canvasHeight);
        g1.setColor(backColor);
        g1.fillRect(0, 0, canvasWidth, canvasHeight);
        if(debug) System.out.println("createImageWithBackground: got Graphics object");
        if(debug) errorMsg = "createImageWithBackground: got Graphics object";
        double k, l;
        if(debug) System.out.println("createImageWithBackground: Starfield created");
        Image dayPlanetImage = dayPlanet.getImage(false);
        Image hourPlanetImage= hourPlanet.getImage(false);
        Image nextPlanetImage = nextPlanet.getImage(false);
        Image specialPlanetImage = specialPlanet.getImage(false);
        Image tmpImg;
        // creating variables for drawString
        if(canvasWidth<=128 || canvasHeight<=128) font=Font.getFont(font.getFace(), font.getStyle(), Font.SIZE_MEDIUM);
        final String optim1="[3] ";
        final String yamag = "yamag";
        final long curTime = cal.getTime().getTime();
        String head, body;
        if(portrait)
        {
            // rescale background image width to canvas width (lock aspect ratio)
            if(debug) System.out.println("createImageWithBackground: Drawable area is portrait!");
            if(debug) errorMsg = "createImageWithBackground: Drawable area is portrait!";
            k = background.getWidth();
            l = background.getHeight();
            double factor = (double)canvasWidth / k;
            background = Planet.scaleImage2(background, (int)Math.ceil(factor*k), (int)Math.ceil(factor*l));
            g0.drawImage(background, 0, (int)Math.floor(canvasHeight-background.getHeight()), Graphics.TOP|Graphics.LEFT);
            if(debug) System.out.println("createImageWithBackground: Draw background earthsun/earthmoon... Completed");
            if(debug) errorMsg = "createImageWithBackground: Draw background earthsun/earthmoon... Completed";
            // compute hour planet dimensions and draw hour planet
            int wh = (int)Math.ceil(0.4*canvasHeight);
            tmpImg = Planet.scaleImage2(hourPlanetImage, wh, wh);
            k = (canvasWidth-tmpImg.getWidth())/2;
            l = (canvasHeight-tmpImg.getHeight())/2;
            g0.drawImage(tmpImg, (int)k, (int)l, Graphics.TOP|Graphics.LEFT);
            hourPlanetCell=new Cell((int)k, (int)l, wh, wh);
            // text for hour planet
            head = "[2] Hour of "+hourPlanet.getName();
            body = Planet.getFormattedTime(hourPlanet.getStartTime(), cal.getTimeZone(), false)+" - "+Planet.getFormattedTime(hourPlanet.getEndTime(), cal.getTimeZone(), false);
            hourTextCell = new TextCell((int)Math.floor(canvasWidth-0.25*canvasWidth), (int)l, (int)Math.floor(0.25*canvasWidth), 6*font.getHeight(), 1, 1, font, head, body, fontColor);
            hourTextCell.setAnchor(Graphics.TOP|Graphics.RIGHT);
            if(debug) System.out.println("createImageWithBackground: Draw hour planet... Completed");
            if(debug) errorMsg = "createImageWithBackground: Draw hour planet... Completed";
            // compute day planet dimensions and draw day planet
            wh = (int)Math.ceil(1.2*wh);
            tmpImg = Planet.scaleImage2(dayPlanetImage, wh, wh);
            if(dayPlanet.getName().equalsIgnoreCase(Planet.chaldean[0])) // special case for saturn as with rings it appear bigger
            {
                ImageTransformationRotate rotate = new ImageTransformationRotate();
                rotate.setAngle(45);
                tmpImg = rotate.process(new SmartImage(tmpImg)).getNativeImageObject();
            }
            k = tmpImg.getWidth()/2;
            l = tmpImg.getHeight()/4;
            g0.drawRegion(tmpImg, (int)k, (int)l, (int)k, 3*(int)l, Sprite.TRANS_NONE, 0, 0, Graphics.TOP|Graphics.LEFT);
            dayPlanetCell=new Cell(0, 0, (int)k, 3*(int)l);
            // text for day planet
            head = "[1] Day of "+dayPlanet.getName();
            body = "till next Sunrise";
            dayTextCell = new TextCell((int)k, 0, canvasWidth-(int)k, font.getHeight()*4, 1, 1, font, head, body, fontColor);
            if(debug) System.out.println("createImageWithBackground: Draw day planet... Completed");
            if(debug) errorMsg = "createImageWithBackground: Draw day planet... Completed";
            // copy image drawn till here to next two images
            g1.drawImage(finalImage[0], 0, 0, Graphics.TOP|Graphics.LEFT);
            if(debug) errorMsg = "createImageWithBackground: Copy image... Completed";
            // compute next planet dimensions and draw next planet
            if(nextPlanet.getName().equalsIgnoreCase(Planet.chaldean[0])) // special case for saturn as without rings it appear small
            {
                wh = (int)Math.ceil(0.667*wh);
                tmpImg = Planet.scaleImage2(nextPlanetImage, wh, wh);
                l = canvasHeight/2;
            }
            else
            {
                wh = (int)Math.ceil(0.5*wh);
                tmpImg = Planet.scaleImage2(nextPlanetImage, wh, wh);
                l = canvasHeight/2;
            }
            g0.drawRegion(tmpImg, 0, 0, (int)Math.floor(wh*0.5), tmpImg.getHeight(), Sprite.TRANS_MIRROR, 0, (int)l, Graphics.TOP|Graphics.LEFT);
            if(debug) errorMsg = "createImageWithBackground: Next planet... Drawn";
            tmpImg = Planet.scaleImage2(specialPlanetImage, wh, wh);
            g1.drawRegion(tmpImg, 0, 0, (int)Math.floor(wh*0.5), tmpImg.getHeight(), Sprite.TRANS_MIRROR, 0, (int)l, Graphics.TOP|Graphics.LEFT);
            if(debug) errorMsg = "createImageWithBackground: Special planet... Drawn";
            nextPlanetCell=new Cell(0, (int)l, (int)Math.floor(wh*0.5), wh);
            // text for next planet
            head = optim1+nextPlanet.getName();
            body = Planet.getNextPlanetTimeString(nextPlanet, curTime, cal.getTimeZone(), false);
            nextTextCell = new TextCell(0, (int)Math.floor(l+0.5*l), (int)Math.floor(0.5*canvasWidth), font.getHeight()*4, 1, 1, font, head, body, fontColor);
            if(debug) errorMsg = "createImageWithBackground: Npl... Created";
            // text for special planet
            head = specialPlanet.getName().equalsIgnoreCase(yamag)?"[3] Yamakantaka":optim1+specialPlanet.getName();
            body = Planet.getNextPlanetTimeString(specialPlanet, curTime, cal.getTimeZone(), false);
            if(debug) errorMsg = head+" "+body+". Created";
            splTextCell = new TextCell(0, (int)Math.floor(l+0.5*l), (int)Math.floor(0.5*canvasWidth), font.getHeight()*4, 1, 1, font, head, body, fontColor);
            if(debug) System.out.println("createImageWithBackground: Draw next planet... Completed");
            if(debug) errorMsg = "createImageWithBackground: Draw next planet... Completed";
        }
        else
        {
            // rescale background image width to canvas width (lock aspect ratio)
            if(debug) System.out.println("createImageWithBackground: Drawable area is landscape!");
            if(debug) errorMsg = "createImageWithBackground: Drawable area is landscape!";
            k = background.getWidth();
            l = background.getHeight();
            double factor = (double)canvasHeight / (double)k; // as the pic gonna rot 90 d, so we've to fit its width wrt canvas height
            background = Planet.scaleImage2(background, (int)Math.floor(factor*k), (int)Math.floor(factor*l));
            g0.drawRegion(background, 0, 0, background.getWidth(), background.getHeight(), Sprite.TRANS_ROT90, 0, 0, Graphics.TOP|Graphics.LEFT);
            if(debug) System.out.println("createImageWithBackground: Draw background earthsun/earthmoon... Completed");
            if(debug) errorMsg = "createImageWithBackground: Draw background earthsun/earthmoon... Completed";
            // compute hour planet dimensions and draw hour planet
            int wh = (int)Math.ceil(0.4*canvasHeight);
            tmpImg = Planet.scaleImage2(hourPlanetImage, wh, wh);
            k = 0.4*canvasWidth;
            l = (canvasHeight-tmpImg.getHeight())/2;
            g0.drawImage(tmpImg, (int)k, (int)l, Graphics.TOP|Graphics.LEFT);
            hourPlanetCell=new Cell((int)k, (int)l, wh, wh);
            // text for hour planet
            head = "[2] Hour of "+hourPlanet.getName();
            body = Planet.getFormattedTime(hourPlanet.getStartTime(), cal.getTimeZone(), false)+" - "+Planet.getFormattedTime(hourPlanet.getEndTime(), cal.getTimeZone(), false);
//            hourTextCell = new TextCell((int)Math.floor(k+wh), (int)Math.floor(l+wh), keypadWidth-(int)Math.floor(k+0.5*wh), tmpFont.getHeight()*5, 0, 0, tmpFont, head, body, fontColor);
            hourTextCell = new TextCell((int)Math.floor(k+0.5*wh), (int)Math.floor(l+wh), canvasWidth-(int)Math.floor(k+0.5*wh), font.getHeight()*5, 0, 0, font, head, body, fontColor);
            hourTextCell.setAnchor(Graphics.TOP|Graphics.HCENTER);
            if(debug) System.out.println("createImageWithBackground: Draw hour planet... Completed");
            if(debug) errorMsg = "createImageWithBackground: Draw hour planet... Completed";
            // compute day planet dimensions and draw day planet
            wh = (int)Math.ceil(1.5*wh);
            if(dayPlanet.getName().equalsIgnoreCase(Planet.chaldean[0])) // special case for saturn as with rings it appear bigger
            {
                ImageTransformationRotate rotate = new ImageTransformationRotate();
                rotate.setAngle(45);
                dayPlanetImage = rotate.process(new SmartImage(dayPlanetImage)).getNativeImageObject();
            }
            tmpImg = Planet.scaleImage2(dayPlanetImage, wh, wh);
            k = wh*0.52;
            l = wh*0.3;
            g0.drawRegion(tmpImg, 0, (int)l, (int)k, (int)Math.ceil(wh*0.7), Sprite.TRANS_NONE, canvasWidth-(int)k, 0, Graphics.TOP|Graphics.LEFT);
            dayPlanetCell=new Cell(canvasWidth-(int)k, 0, (int)k, (int)Math.ceil(wh*0.7));
            // text for day planet
            head = "[1] Day of "+dayPlanet.getName();
            body = "till next Sunrise";
            dayTextCell = new TextCell((int)Math.floor(canvasWidth-3*k), 0, (int)Math.floor(2*k), font.getHeight()*4, 0, 0, font, head, body, fontColor);
            dayTextCell.setAnchor(Graphics.TOP|Graphics.RIGHT);
            if(debug) System.out.println("createImageWithBackground: Draw day planet... Completed");
            if(debug) errorMsg = "createImageWithBackground: Draw day planet... Completed";
            // copy image drawn till here to next two images
            g1.drawImage(finalImage[0], 0, 0, Graphics.TOP|Graphics.LEFT);
            // compute next planet dimensions and draw next planet
            wh = (int)Math.ceil(0.4*wh);
            tmpImg = Planet.scaleImage2(nextPlanetImage, wh, wh);
            k = 0.157*canvasWidth;
            l = 0.1784*canvasHeight;
            g0.drawRegion(tmpImg, 0, 0, wh, wh, Sprite.TRANS_NONE, (int)k, (int)l, Graphics.TOP|Graphics.LEFT);
            tmpImg = Planet.scaleImage2(specialPlanetImage, wh, wh);
            g1.drawRegion(tmpImg, 0, 0, wh, wh, Sprite.TRANS_NONE, (int)k, (int)l, Graphics.TOP|Graphics.LEFT);
            nextPlanetCell=new Cell((int)k, (int)l, wh, wh);
            // text for next planet
            head = optim1+nextPlanet.getName();
            body = Planet.getNextPlanetTimeString(nextPlanet, curTime, cal.getTimeZone(), false);
            nextTextCell = new TextCell((int)k, (int)l+wh, (int)Math.floor(k+0.5*wh), font.getHeight()*6, 0, 0, font, head, body, fontColor);
            nextTextCell.setAnchor(Graphics.TOP|Graphics.HCENTER);
            // text for special planet
            head = specialPlanet.getName().equalsIgnoreCase(yamag)?"[3] Yamakantaka":optim1+specialPlanet.getName();
            body = Planet.getNextPlanetTimeString(specialPlanet, curTime, cal.getTimeZone(), false);
            splTextCell = new TextCell((int)k, (int)l+wh, (int)Math.floor(k+0.5*wh), font.getHeight()*6, 0, 0, font, head, body, fontColor);
            splTextCell.setAnchor(Graphics.TOP|Graphics.HCENTER);
            if(debug) System.out.println("createImageWithBackground: Draw next planet... Completed");
            if(debug) errorMsg = "createImageWithBackground: Draw next planet... Completed";
        }
        // making immutable and background transparent images
        finalImage[0] = Image.createImage(finalImage[0]);
        finalImage[0] = ImageHelpers.makeTransparent(finalImage[0], backColor);
        finalImage[1] = Image.createImage(finalImage[1]);
        finalImage[1] = ImageHelpers.makeTransparent(finalImage[1], backColor);
        tmpCell = new Cell(0, this.getHeight()-fontHeight, this.getWidth(), fontHeight);
        if(debug) System.out.println("createImageWithBackground: method returned");
        if(debug) errorMsg = "createImageWithBackground: method returned";
        return finalImage;
    }

    /**
     * @param placeName the placeName to set
     */
    public void setPlaceName(String placeName)
    {
        this.placeName = placeName;
    }

    public synchronized void updateScreenTexts(long millisec)
    {
        String body = Planet.getNextPlanetTimeString(hinduPlanet, millisec, cal.getTimeZone(), false);
        if(body.indexOf('-')!=-1 && splTextCell.getBodyText().indexOf('-')==-1) // special code for spl planet to detect whether it has enterred current time
        {
            splPlanetTextChangeTrigger = true;
        }
        splTextCell.setHeadAndBodyTexts(splTextCell.getHeadText(), body);
        body = Planet.getNextPlanetTimeString(nextPlanet, millisec, cal.getTimeZone(), false);
        nextTextCell.setHeadAndBodyTexts(nextTextCell.getHeadText(), body);

        topText=placeName+", "+Planet.getFormattedTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false)+" Hrs.";
        if(bottomTexts[0]==null) bottomTexts[0]="Press * for Help";
        bottomTexts[1]=Planet.getDayName(cal.get(Calendar.DAY_OF_WEEK), true);
        bottomTexts[2]=Planet.getFormattedDate(cal.get(Calendar.DATE), cal.get(Calendar.MONTH), cal.get(Calendar.YEAR));
    }

    public boolean getSplPlanetTextChangeTrigger()
    {
        if(splPlanetTextChangeTrigger)
        {
            splPlanetTextChangeTrigger=false;
            return true;
        }
        else
            return false;
    }

    private TextCell[] createKeypad()
    {
        String keys[] = new String[]{" 1 " , " 2 " , " 3 " , " 4 " , " 5 " , " 6 " , " 7 " , " 8 " , " 9 " , " * " , " 0 " , " # " };
        TextCell kc[] = new TextCell[12];
        int cellWidth = this.getWidth()/3;
        int cellHeight = getStandardKeypadCellHeight();
        int j;
        for(int i=0; i<keys.length; i++)
        {
            j = i % 3;
            kc[i] = new TextCell(j*cellWidth, Trigonometry.pureQuotient(i, 3)*cellHeight, cellWidth, cellHeight, 0, 0, font, keys[i], "", 0xff000000);
            kc[i].setAnchor(Graphics.VCENTER|Graphics.HCENTER);
        }
        return kc;
    }

    private int getStandardKeypadCellHeight()
    {
        return (int)Math.floor((0.75*this.getHeight())/4) > fontHeight ? (int)Math.floor((0.75*this.getHeight())/4) : fontHeight;
    }

    private synchronized Image getKeypadImage()
    {
        if(keypadImage==null)
        {
            int standardKeypadCellHeight = getStandardKeypadCellHeight();
            int keypadWidth = this.getWidth();
            int keypadHeight = standardKeypadCellHeight*4;
            Image keypad = Planet.getKeypadImage();
            keypad = Planet.scaleImage2(keypad, keypadWidth/3, standardKeypadCellHeight);
            Image finalImage = Image.createImage(keypadWidth, keypadHeight);
            Graphics hg = finalImage.getGraphics();
            keyCells = createKeypad();
            hg.setColor(0, 0, 0);
            hg.drawRect(keyCells[0].X, keyCells[0].Y, keyCells[0].WIDTH*3, keyCells[0].WIDTH*4);
            for(int i=0; i<keyCells.length; i++)
            {
                hg.drawImage(keypad, keyCells[i].X, keyCells[i].Y, Graphics.TOP|Graphics.LEFT);
                hg.drawRect(keyCells[i].X+2, keyCells[i].Y+2, keyCells[i].WIDTH-2, keyCells[i].HEIGHT-2);
                keyCells[i].drawCell(hg);
            }
            keypadImage= Image.createImage(finalImage);
        }
        return keypadImage;
    }

    private synchronized void paintKeypad()
    {
        keypadTrigger=false;
        if(!keypadIsShowing)
        {
            myGraphics.setColor(0xffc0c0c0);
            myGraphics.drawString("Please wait...", 10, getStandardKeypadCellHeight()*4/2, 0);
            keypadIsShowing=true;
        }
        else
        {
            int tmpcol = myGraphics.getColor();
            myGraphics.drawImage(getKeypadImage(), 0, 0, Graphics.TOP | Graphics.LEFT);
            myGraphics.setColor(0xff0000ff);
            int tmpwid = keyCells[currKey].WIDTH/4;
            int tmphit = keyCells[currKey].HEIGHT/4;
            myGraphics.drawRoundRect(keyCells[currKey].X+tmpwid, keyCells[currKey].Y+tmphit, keyCells[currKey].WIDTH-tmpwid*2, keyCells[currKey].HEIGHT-tmphit*2, 5, 5);
            myGraphics.setColor(tmpcol);
        }
    }

    private int getKeyForNum(int i)
    {
        switch(i)
        {
            case 0:
                return KEY_NUM1;
            case 1:
                return KEY_NUM2;
            case 2:
                return KEY_NUM3;
            case 3:
                return KEY_NUM4;
            case 4:
                return KEY_NUM5;
            case 5:
                return KEY_NUM6;
            case 6:
                return KEY_NUM7;
            case 7:
                return KEY_NUM8;
            case 8:
                return KEY_NUM9;
            case 9:
                return KEY_STAR;
            case 10:
                return KEY_NUM0;
            case 11:
                return KEY_POUND;
            default:
                return KEY_STAR;
        }
    }

    private void displayError(int eCode) // method just for debugging
    {
        int tmpcol = myGraphics.getColor();
        myGraphics.setColor(0xffffffff);
        myGraphics.fillRect(0, 0, this.getWidth(), fontHeight);
        myGraphics.setColor(tmpcol);
        myGraphics.drawString(errorMsg, 0, 0, Graphics.TOP|Graphics.LEFT);
    }

    protected void setError(String err) // method just for debugging
    {
        this.errorMsg = err;
    }

    protected String getError() // method just for debugging
    {
        return errorMsg;
    }
}
