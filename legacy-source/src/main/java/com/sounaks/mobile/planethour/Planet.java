/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.sounaks.mobile.planethour;

import com.j2mearmyknife.image.sources.SmartImage;
import com.j2mearmyknife.image.transformations.ImageTransformationResize;
import com.j2mearmyknife.utils.ImageHelpers;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;

/**
 *
 * @author Sounak Choudhury
 */
public class Planet
{
    private String name;
    private long startTime;
    private long endTime;
    private boolean day;
    private Image selfImage;
//    private static SmartImage simg;
    private static Image sun, star, search, moon, NA, earthsun, earthmoon, keypad;
    private static boolean debug=false;
    public static final String[] hinduSp = new String[]{"Rahu", "Gulika", "YamaG"};
    public static final String[] chaldean = new String[]{"Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon"};
    private static final String planetProp[]={"Saturn is the planet of karma, discipline, patience, boundaries and organization. Saturn supports long term works, career, prisons, hospitals, restraint, limitation, toughness, marriage and spell reversal.",
        "Jupiter is the planet of expansion, joviality, opportunity, intelligence and good luck. Good for increase, higher education and learning, religion, well-wishing, wealth, travel, speculation and being merciful.",
        "Mars involves enthusiasm, energy, passion, protection, aggression, determination and courage. Works related to boldness, some action, initiative, enterprise, daring, exercise and competition favours Mars.",
        "Sun is the planet of power and vitality. An all-purpose planet but does not involve secretive work. Sun supports works related to creativity, amusements, generosity, self-expression, public speaking and recognition. It gives authority, pride, success and happiness.",
        "Venus hour is good for love, luxury, beauty, decorating, shopping for romantic purpose and creativity, pleasure, harmony, pampering, diplomacy, art, music, socializing, relaxing and gardening. A planet of art and beauty in everything.",
        "Mercury is the planet of thought process and communications. This hour is good for Education, travel, thinking, communications, paper work, dealing with siblings, contracts, relatives, neighbor, health and service.",
        "Moon, the mother goddess, deals with our feminine nature, changes and emotions. Works which involves secrets, sympathy, compassion, dealing with public and generally women, dining, nurturing, growth and habitual tasks, favours Moon."
    };
    private static final String spPlanetProp[]={"Rahu symbolises immense desire. As fullfillment of one desire leads to another, it gives no satisfaction. Failures and postponement may occur due to obsession and conflict. But this time is very auspicious to perfom Durga pooja",
        "Gulika is said to be the son of Saturn. An activity during this time period will be repeated once again. Favourable works are: Building a house, buying vehicles and assets, etc.",
        "Yamakantaka is said to be the son of Jupiter. An activity started during this time period may fail at the end. It leads to abrupt ends and failures. Good time for death and death ceremonies.",
    };
    private static int tempMin=0, tempHr=0;
    private static boolean is12hrClock=false;
    private static String temp24HrStr="", temp12HrStr="";
    private static TimeZone tempTz;
    private static final Calendar tempCal=Calendar.getInstance();
    private static Date tempDate;

    public Planet(String name, long startTime, long endTime, boolean day)
    {
        this.name=name;
        this.startTime=startTime;
        this.endTime=endTime;
        this.day=day;
    }

    public void setName(String name)
    {
        this.name=name;
    }

    public String getName()
    {
        return name;
    }

    public void setStartTime(long time)
    {
        this.startTime=time;
    }

    public void setEndTime(long time)
    {
        this.endTime=time;
    }

    public long getStartTime()
    {
        return startTime;
    }

    public long getEndTime()
    {
        return endTime;
    }

    public void setDay(boolean day)
    {
        this.day=day;
    }

    public boolean isDay()
    {
        return day;
    }

    /**
     * Gets a hh:mm am/pm formatted String for the given hours and minutes
     * @param hr The hour(s) input
     * @param mn The minute(s) input
     * @return A String representation of the given hours and minutes
     */
    public synchronized static String getFormattedTime(int hr, int mn, boolean type12hr)
    {
        if(hr==tempHr && mn==tempMin && type12hr==is12hrClock)
        {
            if(type12hr) return temp12HrStr;
            else return temp24HrStr;
        }
        int tmp12Hr;
        if(type12hr)
        {
            if(hr >= 24)
                tmp12Hr=hr - 24;
            else if(hr >= 12)
                tmp12Hr=hr - 12;
            else
                tmp12Hr=hr;
            if(tmp12Hr == 0)
                tmp12Hr = 12;
        }
        else
        {
            tmp12Hr=hr;
        }
        StringBuffer buffer1 = new StringBuffer(8);
        if(tmp12Hr<10) buffer1.append('0');
        buffer1.append(tmp12Hr).append(':');
        if(mn<10) buffer1.append('0');
        buffer1.append(mn);
        temp24HrStr = buffer1.toString();
        if(hr>=12) buffer1.append(" PM");
        else buffer1.append(" AM");
        temp12HrStr = buffer1.toString();
        buffer1=null;
        if(type12hr)
            return temp12HrStr;
        else
            return temp24HrStr;
    }

    public static String getFormattedDate(int day, int month, int year) {
        StringBuffer finalStr = new StringBuffer(12);
        finalStr.append(day);
        if (finalStr.length() == 1) {
            finalStr.insert(0, '0');
        }
        finalStr.append('-');
        switch (month) {
            case Calendar.JANUARY:
                finalStr.append("Jan");
                break;
            case Calendar.FEBRUARY:
                finalStr.append("Feb");
                break;
            case Calendar.MARCH:
                finalStr.append("Mar");
                break;
            case Calendar.APRIL:
                finalStr.append("Apr");
                break;
            case Calendar.MAY:
                finalStr.append("May");
                break;
            case Calendar.JUNE:
                finalStr.append("Jun");
                break;
            case Calendar.JULY:
                finalStr.append("Jul");
                break;
            case Calendar.AUGUST:
                finalStr.append("Aug");
                break;
            case Calendar.SEPTEMBER:
                finalStr.append("Sep");
                break;
            case Calendar.OCTOBER:
                finalStr.append("Oct");
                break;
            case Calendar.NOVEMBER:
                finalStr.append("Nov");
                break;
            case Calendar.DECEMBER:
                finalStr.append("Dec");
                break;
            default:
                finalStr.append("Jan");
                break;
        }
        finalStr.append('-');
        finalStr.append(year);
        return finalStr.toString();
    }

    public static String getFormattedTime(long milliSec, TimeZone tz, boolean type12hr)
    {
        if(tempTz==null)
        {
            tempTz = tz;
            tempCal.setTimeZone(tempTz);
        }
        else
        {
            if(!tempTz.equals(tz))
            {
                tempTz = tz;
                tempCal.setTimeZone(tempTz);
            }
        }
        if(tempDate==null) tempDate = new Date(milliSec);
        tempDate.setTime(milliSec);
        tempCal.setTime(tempDate);
        return getFormattedTime(tempCal.get(Calendar.HOUR_OF_DAY), tempCal.get(Calendar.MINUTE), type12hr);
    }

    public static String formattedTimeString(long milliSec, TimeZone tz)
    {
        if(tempTz==null)
        {
            tempTz = tz;
            tempCal.setTimeZone(tempTz);
        }
        else
        {
            if(!tempTz.equals(tz))
            {
                tempTz = tz;
                tempCal.setTimeZone(tempTz);
            }
        }
        if(tempDate==null) tempDate = new Date(milliSec);
        tempDate.setTime(milliSec);
        tempCal.setTime(tempDate);
        return getFormattedDate(Planet.tempCal.get(Calendar.DATE), Planet.tempCal.get(Calendar.MONTH), Planet.tempCal.get(Calendar.YEAR))+' '+getFormattedTime(tempCal.get(Calendar.HOUR_OF_DAY), tempCal.get(Calendar.MINUTE), true);
    }

    public static String getNextPlanetTimeString(Planet nextPlanet, long curTimeMilliSec, TimeZone timez, boolean longText)
    {
        long npsTime, npeTime;
        long nowTime = curTimeMilliSec; //cal2.getTime().getTime();
        npsTime = nextPlanet.getStartTime();
        npeTime = nextPlanet.getEndTime();
        StringBuffer finalStr=new StringBuffer(14);
        if(npsTime > nowTime)
        {
            npsTime = npsTime - nowTime;
            int hh = Trigonometry.pureQuotient(npsTime, 3600000);
            int mm = Trigonometry.pureQuotient(npsTime % 3600000, 60000);
            finalStr.append("In ");
            if(hh==0) finalStr.append(mm);
            else finalStr.append(hh*60+ mm);
            finalStr.append(" Minutes");
            if(longText)
            {
                finalStr.append(". At ");
                finalStr.append(Planet.getFormattedTime(nextPlanet.getStartTime(), timez, false));
                return finalStr.toString();
            }
            else
                return finalStr.toString();
        }
        else if(npeTime > nowTime && nowTime > npsTime)
        {
            finalStr.append(Planet.getFormattedTime(nextPlanet.getStartTime(), timez, false));
            finalStr.append(" - ");
            finalStr.append(Planet.getFormattedTime(nextPlanet.getEndTime(), timez, false));
            return finalStr.toString();
        }
        return "";
    }

    public static String getDayName(int weekday, boolean fullName)
    {
        String dystr;
        switch(weekday)
        {
            case Calendar.SUNDAY:
                dystr = "Sunday";
                break;
            case Calendar.MONDAY:
                dystr = "Monday";
                break;
            case Calendar.TUESDAY:
                dystr = "Tuesday";
                break;
            case Calendar.WEDNESDAY:
                dystr = "Wednesday";
                break;
            case Calendar.THURSDAY:
                dystr = "Thursday";
                break;
            case Calendar.FRIDAY:
                dystr = "Friday";
                break;
            case Calendar.SATURDAY:
                dystr = "Saturday";
                break;
            default:
                dystr = "Day of Joke";
                break;
        }
        if(!fullName) dystr = new String(dystr.substring(0, 3));
        return dystr;
    }

    protected static Image getEarthSunImage()
    {
        if (earthsun == null)
        {
            try
            {
                earthsun = Image.createImage("/earthsun.png");
            }
            catch (java.io.IOException e)
            {
                if(debug) System.out.println("Image: earthsun.png not found!");
            }
        }
        return earthsun;
    }

    protected static Image getEarthMoonImage()
    {
        if (earthmoon == null)
        {
            try
            {
                earthmoon = Image.createImage("/earthmoon.png");
            }
            catch (java.io.IOException e)
            {
                if(debug) System.out.println("Image: earthmoon.png not found!");
            }
        }
        return earthmoon;
    }

    protected static Image getKeypadImage()
    {
        if (keypad == null)
        {
            try
            {
                keypad = Image.createImage("/keypad.png");
            }
            catch (java.io.IOException e)
            {
                if(debug) System.out.println("Image: keypad.png not found!");
            }
        }
        return keypad;
    }

    protected static Image getSearchIcon()
    {
        if (search == null)
        {
            try
            {
                search = Image.createImage("/search.png");
            }
            catch (java.io.IOException e)
            {
                if(debug) System.out.println("Image: search.png not found!");
            }
        }
        return search;
    }

    protected static Image getImageNA()
    {
        if (NA == null)
        {
            try
            {
                NA = Image.createImage("/na.png");
            }
            catch (java.io.IOException e)
            {
                if(debug) System.out.println("Image: na.png not found!");
            }
        }
        return NA;
    }

    protected static Image getImageSun()
    {
        if (sun == null)
        {
            try
            {
                sun = Image.createImage("/sun.png");
            }
            catch (java.io.IOException e)
            {
                if(debug) System.out.println("Image: sun.png not found!");
            }
        }
        return sun;
    }

    protected static Image getImageMoon()
    {
        if (moon == null)
        {
            try
            {
                moon = Image.createImage("/moon.png");
            }
            catch (java.io.IOException e)
            {
                if(debug) System.out.println("Image: moon.png not found!");
            }
        }
        return moon;
    }

    protected static Image getImageStar()
    {
        if (star == null)
        {
            try
            {
                star = Image.createImage("/star.png");
            }
            catch (java.io.IOException e)
            {
                if(debug) System.out.println("Image: star.png not found!");
            }
        }
        return star;
    }

    protected Image getImage(boolean isSymbol)
    {
        if(name==null || name.equals("") || name.equals("NA")) return getImageNA();
        boolean present = false;
        for(int i=0; i<chaldean.length; i++)
        {
            if(name.equalsIgnoreCase(chaldean[i]))
            {
                present = true;
                break;
            }
            else if(i<3 && name.equalsIgnoreCase(hinduSp[i]))
            {
                    present = true;
                    break;
            }
        }

        if(!present)
            return getImageNA();
        else
        {
            StringBuffer img = new StringBuffer(14);
            img.append('/');
            img.append(name.toLowerCase());
            if(isSymbol) img.append('2');
            //if(!selected) img.append("_1");
            img.append(".png");
            try
            {
                selfImage = Image.createImage(img.toString());
            }
            catch(java.io.IOException e)
            {
                if(debug) System.out.println("getImage() exeption:  "+e.getMessage());
                return getImageNA();
            }
//            img.delete(0, img.length());
            img=null;
            return selfImage;
        }
    }

    public static Image scaleImage2(Image image, int thumbWidth, int thumbHeight) {
        int sourceWidth = image.getWidth();
        int sourceHeight = image.getHeight();
        Image thumb = Image.createImage(thumbWidth, thumbHeight);

        Graphics g = thumb.getGraphics();
        g.setColor(0xff000000);
        g.fillRect(0, 0, thumbWidth, thumbHeight);
        for (int y = 0; y < thumbHeight; y++) {
            for (int x = 0; x < thumbWidth; x++) {
                g.setClip(x, y, 1, 1);
                g.drawImage(image, x - x * sourceWidth / thumbWidth, y - y * sourceHeight / thumbHeight, Graphics.LEFT | Graphics.TOP);
            }
        }
        g=null;
        System.gc();
        return ImageHelpers.makeTransparent(thumb);
    }
    
    public static Image scaleImage(Image original, int newWidth, int newHeight)
    {
        SmartImage simg = new SmartImage(original);
        ImageTransformationResize resizer = new ImageTransformationResize();
        resizer.setTargetDimensions(newWidth, newHeight);
        return resizer.process(simg).getNativeImageObject();
    }

    public synchronized static Image[] createImagesForList(Planet hourPlanets[], int width, int height, Planet thisLord, Planet splPlanetForThisHr, boolean symbolOn, boolean showText, boolean textForCurPlanetOnly)
    {
        if(width <= 0 && height <= 0) width=height=32;
        else if(width <= 0 && height > 0) width=height;
        else if(width > 0 && height <= 0) height=width;
        Image newImage[] = new Image[hourPlanets.length];
        Image plImages[] = new Image[10]; // 7 chaldean and 3 spl planets
        int halfWidth = width/3;
        int imgWid = halfWidth*2;
        Image sunImg = scaleImage2(getImageSun(), imgWid, imgWid);
        Image moonImg = scaleImage2(getImageMoon(), imgWid, imgWid);
        Font smallFont = Font.getDefaultFont();
        smallFont = Font.getFont(smallFont.getFace(), Font.STYLE_PLAIN, Font.SIZE_SMALL);
        int fontHeight = smallFont.getHeight();
        if(debug) System.out.println("Font height + image height= "+height);
        Graphics gg;
        String pName;
        Image tmpImage=null;
        for (int u=0; u<hourPlanets.length; u++)
        {
            pName = hourPlanets[u].getName();
            if(pName.equals(chaldean[0]))
            {
                if(plImages[0]==null) plImages[0] = scaleImage2(hourPlanets[u].getImage(symbolOn), imgWid, imgWid);
                tmpImage = plImages[0];
            }
            else if(pName.equals(chaldean[1]))
            {
                if(plImages[1]==null) plImages[1] = scaleImage2(hourPlanets[u].getImage(symbolOn), imgWid, imgWid);
                tmpImage = plImages[1];
            }
            else if(pName.equals(chaldean[2]))
            {
                if(plImages[2]==null) plImages[2] = scaleImage2(hourPlanets[u].getImage(symbolOn), imgWid, imgWid);
                tmpImage = plImages[2];
            }
            else if(pName.equals(chaldean[3]))
            {
                if(plImages[3]==null) plImages[3] = scaleImage2(hourPlanets[u].getImage(symbolOn), imgWid, imgWid);
                tmpImage = plImages[3];
            }
            else if(pName.equals(chaldean[4]))
            {
                if(plImages[4]==null) plImages[4] = scaleImage2(hourPlanets[u].getImage(symbolOn), imgWid, imgWid);
                tmpImage = plImages[4];
            }
            else if(pName.equals(chaldean[5]))
            {
                if(plImages[5]==null) plImages[5] = scaleImage2(hourPlanets[u].getImage(symbolOn), imgWid, imgWid);
                tmpImage = plImages[5];
            }
            else if(pName.equals(chaldean[6]))
            {
                if(plImages[6]==null) plImages[6] = scaleImage2(hourPlanets[u].getImage(symbolOn), imgWid, imgWid);
                tmpImage = plImages[6];
            }
            else if(pName.equals(hinduSp[0]))
            {
                if(plImages[7]==null) plImages[7] = scaleImage2(hourPlanets[u].getImage(symbolOn), imgWid, imgWid);
                tmpImage = plImages[7];
            }
            else if(pName.equals(hinduSp[1]))
            {
                if(plImages[8]==null) plImages[8] = scaleImage2(hourPlanets[u].getImage(symbolOn), imgWid, imgWid);
                tmpImage = plImages[8];
            }
            else if(pName.equals(hinduSp[2]))
            {
                if(plImages[9]==null) plImages[9] = scaleImage2(hourPlanets[u].getImage(symbolOn), imgWid, imgWid);
                tmpImage = plImages[9];
            }
            else
            {
                tmpImage = Planet.getImageNA();
            }
            newImage[u] = Image.createImage(width, height);
            gg = newImage[u].getGraphics();
            gg.setColor(0x00000000);
            gg.fillRect(0, 0, width, height);
            gg.drawRegion(hourPlanets[u].isDay()?sunImg:moonImg, imgWid*3/4, 0, imgWid/4, imgWid, Sprite.TRANS_NONE, 0, 0, Graphics.TOP | Graphics.LEFT);
            gg.drawImage(tmpImage, halfWidth, 0, Graphics.TOP | Graphics.LEFT);
            gg.setColor(0xffffffff);
            gg.setFont(smallFont);
            if(showText & !textForCurPlanetOnly)
                gg.drawString(hourPlanets[u].getName(), width/2, height-fontHeight, Graphics.TOP | Graphics.HCENTER);
            if(thisLord.equals(hourPlanets[u]) || splPlanetForThisHr != null && splPlanetForThisHr.equals(hourPlanets[u]))
            {
                if(showText & textForCurPlanetOnly)
                    gg.drawString(hourPlanets[u].getName(), width/2, height-fontHeight, Graphics.TOP | Graphics.HCENTER);
                gg.setStrokeStyle(Graphics.DOTTED);
                gg.drawRect(0, 0, width-3, height-3);
            }
        }
        return newImage;
    }

    public static String getProperty(String planetName) {
        if (planetName == null || planetName.equals("") || planetName.equals("NA")) {
            return "";
        }
        for (int i = 0; i < chaldean.length; i++) {
            if (planetName.equalsIgnoreCase(chaldean[i])) {
                return planetProp[i];
            }
        }
        for (int i = 0; i < hinduSp.length; i++) {
            if (planetName.equalsIgnoreCase(hinduSp[i])) {
                return spPlanetProp[i];
            }
        }
        return "";
    }
}
