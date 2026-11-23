/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.sounaks.mobile.planethour;

/**
 *
 * @author Sounak Choudhury
 */
public class Settings
{
    public String listMode;
    public String fullScreenOn;
    public String startImageMode;
    public String mainScreenMode;
    public String animation;
    private final char semiColon=';';
    private final String one = "1";
    private final String zero = "0";
    
    public Settings()
    {
        this.fullScreenOn = zero;
        this.listMode = zero;
        this.startImageMode = one;
        this.mainScreenMode=one;
        this.animation=one;
    }
    
    public Settings(String sets)
    {
        String settingArray[] = PlaceRecord.split(sets, semiColon);
        this.fullScreenOn = settingArray[6];
        this.listMode = settingArray[7];
        this.startImageMode = settingArray[8];
        this.mainScreenMode= settingArray[9];
        this.animation=settingArray[10];
    }
    
    public Settings(boolean fullScreenIsOn, int lmode, int screenMode, int msmode, boolean animationOn)
    {
        this.fullScreenOn = fullScreenIsOn ? one : zero;
        this.listMode =  String.valueOf(lmode);
        this.startImageMode = String.valueOf(screenMode);
        this.mainScreenMode = String.valueOf(msmode);
        this.animation = animationOn ? one : zero;
    }
    
    public static Settings defaultSettings()
    {
        return new Settings(false, 13, MainScreen.HINDU_PLANETS_TEXT, MainScreen.HINDU_PLANETS_TEXT, true);
    }
    
    public boolean isFullScreen()
    {
        if(fullScreenOn.equalsIgnoreCase(one)) return true;
        else return false;
    }
    
    public int getMode()
    {
        int mode;
        try
        {
            mode = Integer.parseInt(startImageMode);
        }
        catch(NumberFormatException ne)
        {
            mode = 1;
        }
        return mode;
    }
    
    public int getMainScreenMode()
    {
        int mode;
        try
        {
            mode = Integer.parseInt(mainScreenMode);
        }
        catch(NumberFormatException ne)
        {
            mode = 1;
        }
        return mode;
    }
        
    public int getListMode()
    {
        int mode;
        try
        {
            mode = Integer.parseInt(listMode);
        }
        catch(NumberFormatException ne)
        {
            mode = 1;
        }
        return mode;
    }
    
    public boolean isAnimated()
    {
        if(animation.equalsIgnoreCase(one)) return true;
        else return false;
    }
        
    public void setFullScreen(boolean on)
    {
        this.fullScreenOn  = on ? one : zero;
    }
    
    public void setMode(int mode)
    {
        this.startImageMode = String.valueOf(mode);
    }
    
    public void setMainScreenMode(int mode)
    {
        this.mainScreenMode = String.valueOf(mode);
    }
    
    public void setListMode(int mode)
    {
        this.listMode = String.valueOf(mode);
    }
    
    public void setAnimation(boolean on)
    {
        this.animation  = on ? one : zero;
    }
    
    public String toString()
    {
        return fullScreenOn+semiColon+listMode+semiColon+startImageMode+semiColon+mainScreenMode+semiColon+animation;
    }
}
