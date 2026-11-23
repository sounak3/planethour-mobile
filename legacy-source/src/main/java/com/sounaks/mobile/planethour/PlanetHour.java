/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.sounaks.mobile.planethour;

import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;
import javax.microedition.lcdui.*;
import javax.microedition.midlet.MIDlet;
import javax.microedition.rms.*;
import org.netbeans.microedition.lcdui.WaitScreen;
import org.netbeans.microedition.lcdui.laf.DefaultColorSchema;
import org.netbeans.microedition.util.Executable;
import org.netbeans.microedition.util.SimpleCancellableTask;

/**
 * @author Sounak Choudhury
 */
public class PlanetHour extends MIDlet implements CommandListener, Runnable, RecordListener, ItemStateListener {

    private boolean midletPaused = false;
    private boolean startFormUpdateSignal = false;
    private boolean mainListUpdateSignal = false;
    private Database placeDatabase;
    private boolean recordStoreModified = false;
    private boolean userEditPlaceCmd=false;
    private boolean fullScreen=false;
    private boolean animation=false;
    private boolean deleteTrigger=false;
    private boolean firstBoot=false;
    private boolean debug=false;
    private int curIndex=0;
    private Calendar cal;
    private long curTime;
    private long sysTime;
    private final String commaStr=", ";
    private final String emptyStr="";
    private final String title="PlanetHour";
    private String findStr=emptyStr;
    public int listMode=1;
    public int screenMode=1;
    public int startupMode=1;
    private Planet planets[], spPlanet[], allPlanets[], thl, nhl, spl, nextDay1stSpPlanet, nextDay1stPlanet;
    private Settings sets;
    private SimpleCancellableTask task;
    private UIUpdater uiup;
    private Thread oneSecThread;
    private MainScreen mainScreen;
    private int mainScreenWidth;
    private int mainScreenHeight;
    private Command itemCommand5;
    private Command itemCommand6;
    private Command itemCommand7;
    private Command itemCommand8;
    private Command itemCommand9;
    private Command itemCommand11;
    private Command itemCommand12;
    private Command itemCommand13;

//<editor-fold defaultstate="collapsed" desc=" Generated Fields ">//GEN-BEGIN:|fields|0|
    private Form placeForm;
    private TextField textField;
    private TextField textField1;
    private ChoiceGroup choiceGroup;
    private TextField textField2;
    private TextField textField3;
    private ChoiceGroup choiceGroup1;
    private TextField textField5;
    private TextField textField4;
    private Alert alert;
    private List placesList;
    private WaitScreen waitScreen;
    private List planetsList;
    private Form settingsForm;
    private ChoiceGroup wallpaperChoices;
    private ChoiceGroup listChoices;
    private ChoiceGroup startupChoice;
    private Alert destroyAlert;
    private Form timeForm;
    private DateField dateField;
    private StringItem stringItem;
    private Form searchCitiesForm;
    private TextField textField6;
    private ChoiceGroup choiceGroup2;
    private Command cancelCommand;
    private Command okCommand;
    private Command exitCommand;
    private Command itemCommand;
    private Command backCommand;
    private Command itemCommand2;
    private Command itemCommand1;
    private Command itemCommand3;
    private Command itemCommand4;
    private Command backCommand1;
    private Command okCommand1;
    private Command destroyCommand;
    private Command itemCommand0;
    private Command cancelDestroyCmd;
    private Ticker ticker;
    private Image image7;
    private Font font2;
//</editor-fold>//GEN-END:|fields|0|
    /**
     * The PlanetHour constructor.
     */
    public PlanetHour()
    {
        synchronized(this)
        {
            placeDatabase=new Database();
            try
            {
                firstBoot = placeDatabase.loadDatabase("Places");
                sets = placeDatabase.getDefaultSettings();
                placeDatabase.addRecordListener(this);
            }
            catch(Exception ee)
            {
                if(debug) System.out.println("Error openning record store.");
                try
                {
                    placeDatabase.closeDatabase();
                    placeDatabase.deleteDatabase("Places");
                }
                catch(Exception e)
                {
                    if(debug) System.out.println("Error deleting record store.");
                }
            }
            cal = Calendar.getInstance(placeDatabase.getDefaultRecord().getTimezone());
            sysTime = curTime = System.currentTimeMillis();
            planets = new Planet[24];
            spPlanet = new Planet[6];
            allPlanets = new Planet[30];
        }
    }

//<editor-fold defaultstate="collapsed" desc=" Generated Methods ">//GEN-BEGIN:|methods|0|
//</editor-fold>//GEN-END:|methods|0|
//<editor-fold defaultstate="collapsed" desc=" Generated Method: initialize ">//GEN-BEGIN:|0-initialize|0|0-preInitialize
    /**
     * Initializes the application. It is called only once when the MIDlet is
     * started. The method is called before the
     * <code>startMIDlet</code> method.
     */
    private void initialize() {//GEN-END:|0-initialize|0|0-preInitialize
        // write pre-initialize user code here
        if(debug) System.out.println("initialize(): "+sets.getMode());
        listMode = sets.getListMode();
        fullScreen=sets.isFullScreen();
        screenMode = sets.getMode();
        startupMode = sets.getMode();
        animation = sets.isAnimated();
        mainScreen = new MainScreen(title, screenMode, cal, animation);
        mainScreen.setTicker(getTicker());
        mainScreen.setFullScreen(fullScreen);
        mainScreen.setLastImageMode(sets.getMainScreenMode());
        mainScreen.addCommand(getItemCommand());
        mainScreen.addCommand(getItemCommand5());
        mainScreen.addCommand(getItemCommand6());
        mainScreen.addCommand(getItemCommand7());
        mainScreen.addCommand(getItemCommand8());
        mainScreen.addCommand(getItemCommand9());
        mainScreen.addCommand(getItemCommand11());
        mainScreen.addCommand(getItemCommand12());
        mainScreen.addCommand(getItemCommand13());
        mainScreen.setCommandListener(this);
        planetsList = new List(title, Choice.IMPLICIT);//GEN-BEGIN:|0-initialize|1|0-postInitialize
        planetsList.setTicker(getTicker());
        planetsList.addCommand(getItemCommand());
        planetsList.addCommand(getBackCommand1());
        planetsList.setCommandListener(this);
        planetsList.setFitPolicy(Choice.TEXT_WRAP_ON);//GEN-END:|0-initialize|1|0-postInitialize
        planetsList.addCommand(getItemCommand8());
        planetsList.addCommand(getItemCommand9());
        planetsList.addCommand(getItemCommand12());
        planetsList.addCommand(getItemCommand13());
        if(startupMode == MainScreen.LIST) planetsList.addCommand(getExitCommand());
        else mainScreen.addCommand(getExitCommand());
        // write post-initialize user code here
        task = new SimpleCancellableTask();
    }//GEN-BEGIN:|0-initialize|2|
//</editor-fold>//GEN-END:|0-initialize|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Method: startMIDlet ">//GEN-BEGIN:|3-startMIDlet|0|3-preAction
    /**
     * Performs an action assigned to the Mobile Device - MIDlet Started point.
     */
    public void startMIDlet() {//GEN-END:|3-startMIDlet|0|3-preAction
        // write pre-action user code here
//GEN-LINE:|3-startMIDlet|1|3-postAction
        // write post-action user code here
        recordStoreModified=true;
        startFormUpdateSignal = true;
        mainListUpdateSignal  = true;
        switchDisplayable(firstBoot?getAlert("Welcome", "Thank you for showing interest in PlanetHour. Please set your location from Options --> Change "
        +"place --> Search. OR Options --> Change place --> Options --> Add place. Thank you."  , AlertType.INFO, Alert.FOREVER):null, getWaitScreen());
    }//GEN-BEGIN:|3-startMIDlet|2|
//</editor-fold>//GEN-END:|3-startMIDlet|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Method: resumeMIDlet ">//GEN-BEGIN:|4-resumeMIDlet|0|4-preAction
    /**
     * Performs an action assigned to the Mobile Device - MIDlet Resumed point.
     */
    public void resumeMIDlet() {//GEN-END:|4-resumeMIDlet|0|4-preAction
        // write pre-action user code here
//GEN-LINE:|4-resumeMIDlet|1|4-postAction
        // write post-action user code here
        oneSecThread = new Thread(this, "OneSecThread");
        oneSecThread.start();
    }//GEN-BEGIN:|4-resumeMIDlet|2|
//</editor-fold>//GEN-END:|4-resumeMIDlet|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Method: switchDisplayable ">//GEN-BEGIN:|5-switchDisplayable|0|5-preSwitch
    /**
     * Switches a current displayable in a display. The
     * <code>display</code> instance is taken from
     * <code>getDisplay</code> method. This method is used by all actions in the
     * design for switching displayable.
     *
     * @param alert the Alert which is temporarily set to the display;
     * if <code>null</code>, then <code>nextDisplayable</code> is set
     * immediately
     * @param nextDisplayable the Displayable to be set
     */
    public void switchDisplayable(Alert alert, Displayable nextDisplayable) {//GEN-END:|5-switchDisplayable|0|5-preSwitch
        // write pre-switch user code here
        try {
            Display display = getDisplay();//GEN-BEGIN:|5-switchDisplayable|1|5-postSwitch
            if (alert == null) {
                display.setCurrent(nextDisplayable);
            } else {
                display.setCurrent(alert, nextDisplayable);
            }//GEN-END:|5-switchDisplayable|1|5-postSwitch
        // write post-switch user code here
        } catch (Exception ise) {
            if(debug) System.out.println("Error displaying alert: "+ise.getMessage());
        }
    }//GEN-BEGIN:|5-switchDisplayable|2|
//</editor-fold>//GEN-END:|5-switchDisplayable|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Method: commandAction for Displayables ">//GEN-BEGIN:|7-commandAction|0|7-preCommandAction
    /**
     * Called by a system to indicated that a command has been invoked on a
     * particular displayable.
     *
     * @param command the Command that was invoked
     * @param displayable the Displayable where the command was invoked
     */
    public void commandAction(Command command, Displayable displayable) {//GEN-END:|7-commandAction|0|7-preCommandAction
        // write pre-action user code here
        if (displayable == destroyAlert) {//GEN-BEGIN:|7-commandAction|1|190-preAction
            if (command == cancelDestroyCmd) {//GEN-END:|7-commandAction|1|190-preAction
                // write pre-action user code here
                if(screenMode!=MainScreen.LIST) switchDisplayable(null, mainScreen);
                else switchDisplayable(null, planetsList);
//GEN-LINE:|7-commandAction|2|190-postAction
                // write post-action user code here
            } else if (command == destroyCommand) {//GEN-LINE:|7-commandAction|3|188-preAction
                // write pre-action user code here
                deleteTrigger = true;
                exitMIDlet();
//GEN-LINE:|7-commandAction|4|188-postAction
                // write post-action user code here
            }//GEN-BEGIN:|7-commandAction|5|44-preAction
        } else if (displayable == placeForm) {
            if (command == cancelCommand) {//GEN-END:|7-commandAction|5|44-preAction
                // write pre-action user code here
                displayPlacesList();
//GEN-LINE:|7-commandAction|6|44-postAction
                // write post-action user code here
            } else if (command == okCommand) {//GEN-LINE:|7-commandAction|7|42-preAction
                // write pre-action user code here
                AlertType alertType = AlertType.ERROR;
                String alertTitle = "Invalid Input";
                String alertMessage = verifyInputs();
                if(debug) System.out.println("Place Form: Ok pressed");
//GEN-LINE:|7-commandAction|8|42-postAction
                // write post-action user code here
                if(alertMessage != null)
                {
                    if( debug) System.out.println("Place Form: Alert: "+alertMessage);
                    switchDisplayable(getAlert(alertTitle, alertMessage, alertType, Alert.FOREVER), getPlaceForm());
                }
                else {
                    String errorOccured=emptyStr;
                    PlaceRecord plr=new PlaceRecord(textField.getString(), textField1.getString()+":"+textField4.getString(), choiceGroup.isSelected(0), textField2.getString()+":"+textField5.getString(), choiceGroup1.isSelected(0), textField3.getString());
                    try {
                        if(userEditPlaceCmd) {
                                placeDatabase.updatePlace(plr);
                                placesList.set(curIndex, plr.place_name, null);
                        } else {
                                placeDatabase.addPlace(plr);
                                placesList.append(plr.place_name, null);
                        }
                    } catch (RecordStoreNotOpenException ex) {
                        errorOccured=ex.getMessage();
                    } catch (RecordStoreFullException ex) {
                        errorOccured=ex.getMessage();
                    } catch (RecordStoreException ex) {
                        errorOccured=ex.getMessage();
                    } finally {
                        if(errorOccured.equals(emptyStr))
                        {
                            textField.setConstraints(TextField.ANY); // re-enabling editing place name
                            if(debug) System.out.println("Place Form: Place text field reset to editable");
                            switchDisplayable(getAlert(userEditPlaceCmd?"Edit done!":"Place Added", "Place "+plr.place_name+(userEditPlaceCmd?" is modified successfully":" is added successfully"), AlertType.CONFIRMATION, 3000), getPlacesList());
                            if(debug) System.out.println("Place Form: Displayed alert");
                            if(placesList.isShown()) placesList.setSelectedIndex(placeDatabase.getDefaultRecordIndex(), true);
                        }
                        else
                        {
                            if(debug) System.out.println("Place Form: Error: "+errorOccured);
                            switchDisplayable(getAlert("Failed", errorOccured, alertType, 7000), getPlaceForm());
                        }
                        userEditPlaceCmd=false;
                        alert=null;
                    }
                }
            }//GEN-BEGIN:|7-commandAction|9|68-preAction
        } else if (displayable == placesList) {
            if (command == List.SELECT_COMMAND) {//GEN-END:|7-commandAction|9|68-preAction
                // this is select command through implicit selection
                placesListAction();//GEN-LINE:|7-commandAction|10|68-postAction
            } else if (command == backCommand) {//GEN-LINE:|7-commandAction|11|72-preAction
                // this is back command for going back to main list
                if(screenMode!=MainScreen.LIST) switchDisplayable(null, mainScreen);
                else switchDisplayable(null, planetsList);
//GEN-LINE:|7-commandAction|12|72-postAction
            } else if (command == itemCommand0) {//GEN-LINE:|7-commandAction|13|192-preAction
                // write pre-action user code here
                switchDisplayable(null, getSearchCitiesForm());//GEN-LINE:|7-commandAction|14|192-postAction
                // write post-action user code here
            } else if (command == itemCommand1) {//GEN-LINE:|7-commandAction|15|75-preAction
                // this is add place command in list
                switchDisplayable(null, getPlaceForm());//GEN-LINE:|7-commandAction|16|75-postAction
                updatePlaceForm(new PlaceRecord());
                userEditPlaceCmd=false;
            } else if (command == itemCommand2) {//GEN-LINE:|7-commandAction|17|77-preAction
                // this is command select, through menu
                placesList.setSelectedIndex(placesList.getSelectedIndex(), true);
//GEN-LINE:|7-commandAction|18|77-postAction
                placesListAction();
            } else if (command == itemCommand3) {//GEN-LINE:|7-commandAction|19|82-preAction
                // this is edit command in place list
                curIndex = placesList.getSelectedIndex();
                PlaceRecord plr=placeDatabase.getRecord(placesList.getString(curIndex));
                switchDisplayable(null, getPlaceForm());
//GEN-LINE:|7-commandAction|20|82-postAction
                updatePlaceForm(plr);
                textField.setConstraints(TextField.UNEDITABLE); // because place name should not be edited
                userEditPlaceCmd=true;
            } else if (command == itemCommand4) {//GEN-LINE:|7-commandAction|21|84-preAction
                // this is remove or delete command in place list
                curIndex = placesList.getSelectedIndex();
                if(debug) System.out.println("Index selected: "+curIndex);
//GEN-LINE:|7-commandAction|22|84-postAction
                PlaceRecord plr=placeDatabase.getRecord(placesList.getString(curIndex));
                String errorOccured=emptyStr;
                try {
                    placeDatabase.removePlace(plr);
                    if(debug) System.out.println("New Index: "+placeDatabase.getDefaultRecordIndex());
                    if(placeDatabase.getDefaultRecordIndex() >= 0)
                    {
                        placesList.setSelectedIndex(placeDatabase.getDefaultRecordIndex(), true);
                        if(debug) System.out.println("List selection succeeded.");
                        placesList.delete(curIndex);
                        if(debug) System.out.println("Delete from list done.");
                    }
                } catch (RecordStoreNotOpenException ex) {
                    errorOccured=ex.getMessage();
                } catch (RecordStoreFullException ex) {
                    errorOccured=ex.getMessage();
                } catch (RecordStoreException ex) {
                    errorOccured=ex.getMessage();
                } catch (IndexOutOfBoundsException ex) {
                    errorOccured=ex.getMessage();
                }
                if(debug) System.out.println(errorOccured);
                if(errorOccured.equals(emptyStr))
                {
                    switchDisplayable(getAlert("Place Removed", "Place "+plr.place_name+" is deleted successfully", AlertType.CONFIRMATION, 3000), getPlacesList());
                    placesList.setSelectedIndex(placeDatabase.getDefaultRecordIndex(), true);
                }
                else switchDisplayable(null, getAlert("Failed", errorOccured, AlertType.ERROR, 3000));
            }//GEN-BEGIN:|7-commandAction|23|131-preAction
        } else if (displayable == planetsList) {
            if (command == List.SELECT_COMMAND) {//GEN-END:|7-commandAction|23|131-preAction
                // write pre-action user code here
                planetsListAction();//GEN-LINE:|7-commandAction|24|131-postAction
                // write post-action user code here
            } else if (command == backCommand1) {//GEN-LINE:|7-commandAction|25|134-preAction
                // write pre-action user code here
                mainScreen.setImageMode(mainScreen.getLastImageMode());
                if(!startFormUpdateSignal) updateMainScreen(placeDatabase.getDefaultRecord());
                switchDisplayable(null, mainScreen);
//GEN-LINE:|7-commandAction|26|134-postAction
                // write post-action user code here
            } else if (command == exitCommand) {                                            
                // write pre-action user code here
                exitMIDlet();        
            } else if (command == itemCommand8) { // settings form
                // write pre-action user code here
                displaySettingsForm();
            } else if (command == itemCommand9) { // time form
                // write pre-action user code here
                switchDisplayable(null, getTimeForm());
                // write post-action user code here
            } else if (command == itemCommand12) { // about alert
                // write pre-action user code here
                displayAboutAlert();
                // write post-action user code here
            } else if (command == itemCommand13) { // reset app alert
                // write post-action user code here
                switchDisplayable(null, getDestroyAlert());
                // write post-action user code here
            } else if (command == itemCommand) {//GEN-LINE:|7-commandAction|27|133-preAction
                // write pre-action user code here // places form
                displayPlacesList();
//GEN-LINE:|7-commandAction|28|133-postAction
                // write post-action user code here
            }//GEN-BEGIN:|7-commandAction|29|210-preAction
        } else if (displayable == searchCitiesForm) {
            if (command == cancelCommand) {//GEN-END:|7-commandAction|29|210-preAction
                // write pre-action user code here
                switchDisplayable(null, getPlacesList());//GEN-LINE:|7-commandAction|30|210-postAction
                // write post-action user code here
            } else if (command == okCommand) {//GEN-LINE:|7-commandAction|31|211-preAction
                // write pre-action user code here
                getChoiceGroup2().setSelectedIndex(getChoiceGroup2().getSelectedIndex(), true);
//GEN-LINE:|7-commandAction|32|211-postAction
                // write post-action user code here
                choiceGroupAction();
            }//GEN-BEGIN:|7-commandAction|33|173-preAction
        } else if (displayable == settingsForm) {
            if (command == backCommand) {//GEN-END:|7-commandAction|33|173-preAction
                // write pre-action user code here
//GEN-LINE:|7-commandAction|34|173-postAction
                if(screenMode!=MainScreen.LIST) switchDisplayable(null, mainScreen);
                else switchDisplayable(null, planetsList);
                // write post-action user code here
            } else if (command == okCommand1) {//GEN-LINE:|7-commandAction|35|172-preAction
                // write pre-action user code here
                mainScreen.ANIMATED=false;
                mainScreen.startStopAnimation();
                boolean selection[] = new boolean[4];
                listChoices.getSelectedFlags(selection);
                listMode = getListMode(selection[0], selection[1], selection[2], selection[3]);
                sets.setListMode(listMode);
                selection =new boolean[3];
                wallpaperChoices.getSelectedFlags(selection);
                int newMode = getWallpaperMode(selection[0], selection[1]);
                if(screenMode==MainScreen.LIST) screenMode=newMode;
                else mainScreen.setImageMode(newMode);
                if(startupChoice.isSelected(1)) startupMode = MainScreen.LIST;
                else startupMode = screenMode;
                animation=selection[2];
                mainScreen.ANIMATED=animation;
                mainScreen.appStart=true;
//GEN-LINE:|7-commandAction|36|172-postAction
                startFormUpdateSignal=true;
                mainListUpdateSignal=true;
                if(sets.isFullScreen()!=startupChoice.isSelected(0) || startupMode != sets.getMode())
                {
                    sets.setFullScreen(startupChoice.isSelected(0));
                    switchDisplayable(getAlert(title,"Fullscreen and other App start-up settings will be applied at next start-up.", AlertType.INFO, Alert.FOREVER), getWaitScreen());
                }
                else
                {
                    switchDisplayable(null, getWaitScreen());
                }
                // write post-action user code here
            }//GEN-BEGIN:|7-commandAction|37|181-preAction
        } else if (displayable == timeForm) {
            if (command == cancelCommand) {//GEN-END:|7-commandAction|37|181-preAction
                // write pre-action user code here
//GEN-LINE:|7-commandAction|38|181-postAction
                if(screenMode!=MainScreen.LIST) switchDisplayable(null, mainScreen);
                else switchDisplayable(null, planetsList);
                // write post-action user code here
            } else if (command == okCommand1) {//GEN-LINE:|7-commandAction|39|180-preAction
                // write pre-action user code here
                int hr=cal.get(Calendar.HOUR_OF_DAY);
                int mn=cal.get(Calendar.MINUTE);
                int sc=cal.get(Calendar.SECOND);
                cal.setTime(dateField.getDate());
                cal.set(Calendar.HOUR_OF_DAY, hr);
                cal.set(Calendar.MINUTE, mn);
                cal.set(Calendar.SECOND, sc);
                curTime = cal.getTime().getTime();
                recordStoreModified=true;
                startFormUpdateSignal=true;
                mainListUpdateSignal=true;
                switchDisplayable(null, getWaitScreen());
//GEN-LINE:|7-commandAction|40|180-postAction
                // write post-action user code here
            }//GEN-BEGIN:|7-commandAction|41|145-preAction
        } else if (displayable == waitScreen) {
            if (command == WaitScreen.FAILURE_COMMAND) {//GEN-END:|7-commandAction|41|145-preAction
                String exitText = task.hasFailed()?task.getFailureMessage():"App failed for unknown reason!";
                waitScreen.setText(exitText+"\nExit in...3 sec.");
                // write pre-action user code here
//GEN-LINE:|7-commandAction|42|145-postAction
                // write post-action user code here
                if(debug) System.out.println("Wait screen failed: "+exitText);
                try {
                    Thread.sleep(1000);
                    waitScreen.setText(exitText+"\nExit in...2 sec.");
                    Thread.sleep(1000);
                    waitScreen.setText(exitText+"\nExit in...1 sec.");
                    Thread.sleep(1000);
                } catch(InterruptedException ie) {
                    if(debug) System.out.println("Exitting... still some process interrupted exit!");
                }
                exitMIDlet();
            } else if (command == WaitScreen.SUCCESS_COMMAND) {//GEN-LINE:|7-commandAction|43|144-preAction
                // write pre-action user code here
                if(debug) System.out.println("Wait screen success!");
                if(!midletPaused || !mainScreen.getExitTrigger())
                {
                    cal.setTimeZone(placeDatabase.getDefaultRecord().getTimezone());
                    if(screenMode!=MainScreen.LIST) switchDisplayable(null, mainScreen);
                    else switchDisplayable(null, planetsList);
                }
//GEN-LINE:|7-commandAction|44|144-postAction
                // write post-action user code here
                if(debug) System.out.println("Wait screen success! main="+startFormUpdateSignal+", list="+mainListUpdateSignal);
                startFormUpdateSignal = false;
                mainListUpdateSignal = false;
                waitScreen.setTask(null);
                waitScreen = null;
                if(!midletPaused || !mainScreen.getExitTrigger())
                {
                    task.setExecutable(null);
                    uiup=null;
                    if(debug) System.out.println("STARTING===========================THREAD");
                    oneSecThread = new Thread(this, "OneSecThread");
                    oneSecThread.start();
                }
                System.gc();
            }
        } else if(displayable == mainScreen) {
            if(command == exitCommand) {
                exitMIDlet();
            } else if (command == itemCommand) {
                displayPlacesList();
            } else if(command == itemCommand5) { // switching to list
                mainScreen.setImageMode(MainScreen.LIST);
            } else if(command == itemCommand6) { // toggle text
                mainScreen.toggleText();
            } else if(command == itemCommand7) { // toggle hindu planets
                mainScreen.toggleSpecialPlanet();
            } else if(command == itemCommand8) { // settings form
                displaySettingsForm();
            } else if (command == itemCommand9) { // time form
                switchDisplayable(null, getTimeForm());
            } else if (command == itemCommand11) { // help alert
                displayHelpAlert();
            } else if (command == itemCommand12) { // about alert
                displayAboutAlert();
            } else if (command == itemCommand13) { // reset app alert
                switchDisplayable(null, getDestroyAlert());
            }//GEN-BEGIN:|7-commandAction|45|7-postCommandAction
        }//GEN-END:|7-commandAction|45|7-postCommandAction
        // write post-action user code here
    }//GEN-BEGIN:|7-commandAction|46|
//</editor-fold>//GEN-END:|7-commandAction|46|

    /**
     * Updates the place form when invoked with edit data.
     * @param plr The place record data to be edited.
     */
    private void updatePlaceForm(PlaceRecord plr)
    {
        textField.setString(plr.place_name);
        textField.setConstraints(curIndex);
        if(debug) System.out.println("updatePlaceForm:"+plr.place_name);
        String latPart[]=PlaceRecord.split(plr.latitude, ':');
        textField1.setString(latPart[0]);
        if(debug) System.out.println("updatePlaceForm:"+latPart[0]);
        textField4.setString(latPart[1]);
        if(debug) System.out.println("updatePlaceForm:"+latPart[1]);
        choiceGroup.setSelectedFlags(new boolean[]{plr.north_south, !plr.north_south});
        if(debug) System.out.println("updatePlaceForm:"+plr.north_south);
        String longPart[]=PlaceRecord.split(plr.longitude, ':');
        textField2.setString(longPart[0]);
        if(debug) System.out.println("updatePlaceForm:"+longPart[0]);
        textField5.setString(longPart[1]);
        if(debug) System.out.println("updatePlaceForm:"+longPart[1]);
        choiceGroup1.setSelectedFlags(new boolean[]{plr.east_west, !plr.east_west});
        if(debug) System.out.println("updatePlaceForm:"+plr.east_west);
        textField3.setString(plr.time_zone);
        if(debug) System.out.println("updatePlaceForm:"+plr.time_zone);
    }

    /**
     * Method to verify inputs in the place form.
     * @return A null value if all input constraints are OK, else a <code>String</code> indicating the error as message
     */
    private String verifyInputs()
    {
        String alertMessage=null;
        String invalidCharsForName = PlaceRecord.getInvalidChars(textField.getString().toLowerCase(),"abcdefghijklmnopqrstuvwxyz,.-&()[]{}/<>1234567890");
        String invalidLatitudeCause = PlaceRecord.checkLatitudeError(textField1.getString(), textField4.getString());
        String invalidLongitudeCause = PlaceRecord.checkLongitudeError(textField2.getString(), textField5.getString());
        String invalidTimezoneCause = PlaceRecord.checkTimezoneError(textField3.getString());
        if(textField.getString().equals(emptyStr))
        {
            alertMessage = "Place name cannot be left blank.";
        }
        else if(invalidCharsForName!=null)
        {
            alertMessage = "Invalid characters in place name: "+invalidCharsForName;
        }
        else if(invalidLatitudeCause!=null)
        {
            alertMessage = invalidLatitudeCause;
        }
        else if(invalidLongitudeCause!=null)
        {
            alertMessage = invalidLongitudeCause;
        }
        else if(invalidTimezoneCause!=null)
        {
            alertMessage = invalidTimezoneCause;
        }
        return alertMessage;
    }

    private int getWallpaperMode(boolean textOn, boolean hinduPlOn)
    {
        int scrMode=0;
        if(!textOn & !hinduPlOn) scrMode = MainScreen.WALLPAPER;
        else if(textOn & !hinduPlOn) scrMode = MainScreen.WALLPAPER_WITH_TEXT;
        else if(!textOn & hinduPlOn)  scrMode = MainScreen.HINDU_PLANETS;
        else if(textOn & hinduPlOn) scrMode = MainScreen.HINDU_PLANETS_TEXT;
        return scrMode;
    }

    private boolean[] setWallpaperMode(int wmode, boolean ani)
    {
        boolean wall_text=false;
        boolean wall_hp=false;
        switch(wmode)
        {
            case MainScreen.WALLPAPER:
                break;
            case MainScreen.WALLPAPER_WITH_TEXT:
                wall_text=true;
                break;
            case MainScreen.HINDU_PLANETS:
                wall_hp=true;
                break;
            case MainScreen.HINDU_PLANETS_TEXT:
                wall_hp=true;
                wall_text=true;
                break;
        }
        return new boolean[]{wall_text, wall_hp, ani};
    }

    private boolean[] setListMode(int lmode)
    {
        boolean list_showSymbol=false;
        boolean list_textInImg=false;
        boolean list_textInList=false;
        boolean list_textForCurPlanets=false;
        switch(lmode)
        {
            case 1:
                list_showSymbol=true;
                break;
            case 2:
                list_textInImg=true;
                break;
            case 3:
                list_showSymbol=true;
                list_textInImg=true;
                break;
            case 4:
                list_textInList=true;
                break;
            case 5:
                list_showSymbol=true;
                list_textInList=true;
                break;
            case 6:
                list_textInImg=true;
                list_textInList=true;
                break;
            case 7:
                list_showSymbol=true;
                list_textInImg=true;
                list_textInList=true;
                break;
            case 8:
                list_textForCurPlanets=true;
                break;
            case 9:
                list_showSymbol=true;
                list_textForCurPlanets=true;
                break;
            case 10:
                list_textInImg=true;
                list_textForCurPlanets=true;
                break;
            case 11:
                list_showSymbol=true;
                list_textInImg=true;
                list_textForCurPlanets=true;
                break;
            case 12:
                list_textInList=true;
                list_textForCurPlanets=true;
                break;
            case 13:
                list_showSymbol=true;
                list_textInList=true;
                list_textForCurPlanets=true;
                break;
            case 14:
                list_textInImg=true;
                list_textInList=true;
                list_textForCurPlanets=true;
                break;
            case 15:
                list_showSymbol=true;
                list_textInImg=true;
                list_textInList=true;
                list_textForCurPlanets=true;
                break;
        }
        return new boolean[]{list_showSymbol, list_textInImg, list_textInList, list_textForCurPlanets};
    }

    private int getListMode(boolean list_showSymbol, boolean list_textInImg, boolean list_textInList, boolean list_textForCurPlanets)
    {
        int finalMode=0;
        if(list_showSymbol & list_textInImg & list_textInList & list_textForCurPlanets) finalMode=15;
        else if(!list_showSymbol & list_textInImg & list_textInList & list_textForCurPlanets) finalMode=14;
        else if(list_showSymbol & !list_textInImg & list_textInList & list_textForCurPlanets) finalMode=13;
        else if(!list_showSymbol & !list_textInImg & list_textInList & list_textForCurPlanets) finalMode=12;
        else if(list_showSymbol & list_textInImg & !list_textInList & list_textForCurPlanets) finalMode=11;
        else if(!list_showSymbol & list_textInImg & !list_textInList & list_textForCurPlanets) finalMode=10;
        else if(list_showSymbol & !list_textInImg & !list_textInList & list_textForCurPlanets) finalMode=9;
        else if(!list_showSymbol & !list_textInImg & !list_textInList & list_textForCurPlanets) finalMode=8;
        else if(list_showSymbol & list_textInImg & list_textInList & !list_textForCurPlanets) finalMode=7;
        else if(!list_showSymbol & list_textInImg & list_textInList & !list_textForCurPlanets) finalMode=6;
        else if(list_showSymbol & !list_textInImg & list_textInList & !list_textForCurPlanets) finalMode=5;
        else if(!list_showSymbol & !list_textInImg & list_textInList & !list_textForCurPlanets) finalMode=4;
        else if(list_showSymbol & list_textInImg & !list_textInList & !list_textForCurPlanets) finalMode=3;
        else if(!list_showSymbol & list_textInImg & !list_textInList & !list_textForCurPlanets) finalMode=2;
        else if(list_showSymbol & !list_textInImg & !list_textInList & !list_textForCurPlanets) finalMode=1;
        return finalMode;
    }

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: placeForm ">//GEN-BEGIN:|21-getter|0|21-preInit
    /**
     * Returns an initialized instance of placeForm component.
     *
     * @return the initialized component instance
     */
    public Form getPlaceForm() {
        if (placeForm == null) {//GEN-END:|21-getter|0|21-preInit
            // write pre-init user code here
            placeForm = new Form("Place Adder", new Item[]{getTextField(), getTextField1(), getTextField4(), getChoiceGroup(), getTextField2(), getTextField5(), getChoiceGroup1(), getTextField3()});//GEN-BEGIN:|21-getter|1|21-postInit
            placeForm.addCommand(getOkCommand());
            placeForm.addCommand(getCancelCommand());
            placeForm.setCommandListener(this);//GEN-END:|21-getter|1|21-postInit
            // write post-init user code here
        }//GEN-BEGIN:|21-getter|2|
        return placeForm;
    }
//</editor-fold>//GEN-END:|21-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: textField ">//GEN-BEGIN:|23-getter|0|23-preInit
    /**
     * Returns an initialized instance of textField component.
     *
     * @return the initialized component instance
     */
    public TextField getTextField() {
        if (textField == null) {//GEN-END:|23-getter|0|23-preInit
            // write pre-init user code here
            textField = new TextField("Place Name:", emptyStr, 32, TextField.ANY);//GEN-LINE:|23-getter|1|23-postInit
            // write post-init user code here
        }//GEN-BEGIN:|23-getter|2|
        return textField;
    }
//</editor-fold>//GEN-END:|23-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: textField1 ">//GEN-BEGIN:|27-getter|0|27-preInit
    /**
     * Returns an initialized instance of textField1 component.
     *
     * @return the initialized component instance
     */
    public TextField getTextField1() {
        if (textField1 == null) {//GEN-END:|27-getter|0|27-preInit
            // write pre-init user code here
            textField1 = new TextField("Latitude Information:", emptyStr, 2, TextField.NUMERIC);//GEN-BEGIN:|27-getter|1|27-postInit
            textField1.setLayout(ImageItem.LAYOUT_DEFAULT);//GEN-END:|27-getter|1|27-postInit
            // write post-init user code here
        }//GEN-BEGIN:|27-getter|2|
        return textField1;
    }
//</editor-fold>//GEN-END:|27-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: choiceGroup ">//GEN-BEGIN:|28-getter|0|28-preInit
    /**
     * Returns an initialized instance of choiceGroup component.
     *
     * @return the initialized component instance
     */
    public ChoiceGroup getChoiceGroup() {
        if (choiceGroup == null) {//GEN-END:|28-getter|0|28-preInit
            // write pre-init user code here
            choiceGroup = new ChoiceGroup("Minute(s)", Choice.EXCLUSIVE);//GEN-BEGIN:|28-getter|1|28-postInit
            choiceGroup.append("North", null);
            choiceGroup.append("South", null);
            choiceGroup.setLayout(ImageItem.LAYOUT_DEFAULT);
            choiceGroup.setFitPolicy(Choice.TEXT_WRAP_ON);
            choiceGroup.setSelectedFlags(new boolean[]{true, false});//GEN-END:|28-getter|1|28-postInit
            // write post-init user code here
        }//GEN-BEGIN:|28-getter|2|
        return choiceGroup;
    }
//</editor-fold>//GEN-END:|28-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: textField2 ">//GEN-BEGIN:|31-getter|0|31-preInit
    /**
     * Returns an initialized instance of textField2 component.
     *
     * @return the initialized component instance
     */
    public TextField getTextField2() {
        if (textField2 == null) {//GEN-END:|31-getter|0|31-preInit
            // write pre-init user code here
            textField2 = new TextField("Longitude Information:", emptyStr, 3, TextField.NUMERIC);//GEN-LINE:|31-getter|1|31-postInit
            // write post-init user code here
        }//GEN-BEGIN:|31-getter|2|
        return textField2;
    }
//</editor-fold>//GEN-END:|31-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: choiceGroup1 ">//GEN-BEGIN:|32-getter|0|32-preInit
    /**
     * Returns an initialized instance of choiceGroup1 component.
     *
     * @return the initialized component instance
     */
    public ChoiceGroup getChoiceGroup1() {
        if (choiceGroup1 == null) {//GEN-END:|32-getter|0|32-preInit
            // write pre-init user code here
            choiceGroup1 = new ChoiceGroup("Minute(s)", Choice.EXCLUSIVE);//GEN-BEGIN:|32-getter|1|32-postInit
            choiceGroup1.append("East", null);
            choiceGroup1.append("West", null);
            choiceGroup1.setLayout(ImageItem.LAYOUT_DEFAULT);
            choiceGroup1.setFitPolicy(Choice.TEXT_WRAP_ON);
            choiceGroup1.setSelectedFlags(new boolean[]{true, false});//GEN-END:|32-getter|1|32-postInit
            // write post-init user code here
        }//GEN-BEGIN:|32-getter|2|
        return choiceGroup1;
    }
//</editor-fold>//GEN-END:|32-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: textField3 ">//GEN-BEGIN:|35-getter|0|35-preInit
    /**
     * Returns an initialized instance of textField3 component.
     *
     * @return the initialized component instance
     */
    public TextField getTextField3() {
        if (textField3 == null) {//GEN-END:|35-getter|0|35-preInit
            // write pre-init user code here
            textField3 = new TextField("Time Zone Information:", emptyStr, 5, TextField.ANY);//GEN-LINE:|35-getter|1|35-postInit
            // write post-init user code here
        }//GEN-BEGIN:|35-getter|2|
        return textField3;
    }
//</editor-fold>//GEN-END:|35-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: okCommand ">//GEN-BEGIN:|41-getter|0|41-preInit
    /**
     * Returns an initialized instance of okCommand component.
     *
     * @return the initialized component instance
     */
    public Command getOkCommand() {
        if (okCommand == null) {//GEN-END:|41-getter|0|41-preInit
            // write pre-init user code here
            okCommand = new Command("Ok", "Save", Command.OK, 0);//GEN-LINE:|41-getter|1|41-postInit
            // write post-init user code here
        }//GEN-BEGIN:|41-getter|2|
        return okCommand;
    }
//</editor-fold>//GEN-END:|41-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: cancelCommand ">//GEN-BEGIN:|43-getter|0|43-preInit
    /**
     * Returns an initialized instance of cancelCommand component.
     *
     * @return the initialized component instance
     */
    public Command getCancelCommand() {
        if (cancelCommand == null) {//GEN-END:|43-getter|0|43-preInit
            // write pre-init user code here
            cancelCommand = new Command("Cancel", Command.BACK, 0);//GEN-LINE:|43-getter|1|43-postInit
            // write post-init user code here
        }//GEN-BEGIN:|43-getter|2|
        return cancelCommand;
    }
//</editor-fold>//GEN-END:|43-getter|2|

    private synchronized void fillPlanetsArray(PlaceRecord currec, Date date)
    {
        // Get calendar instance based on Place record time zone. Set the date parameter to this calendar.
        Calendar cal2 = Calendar.getInstance(currec.getTimezone());
        cal2.setTime(date);
        long nowTime = cal2.getTime().getTime();
        if(waitScreen!=null) waitScreen.setText("5%");
        if(debug) System.out.println("Now time: "+nowTime+" "+Planet.formattedTimeString(nowTime, cal2.getTimeZone()));
        long time12am = currec.get12amTime(date);
        if(debug) System.out.println("12 AM time: "+Planet.formattedTimeString(time12am, cal2.getTimeZone()));
        long todayRise = currec.getRiseOrSetTime(date, true);
        if(debug) System.out.println("Rise time: "+todayRise+" "+Planet.formattedTimeString(todayRise, cal2.getTimeZone()));
        // Set calendar to previous date if the given date(time) is after 12 am but before sunrise...
        if(nowTime >= time12am && nowTime < todayRise)
        {
            if(debug) System.out.println("Nowtime is after midnight");
            if(cal2.get(Calendar.DATE) == 1)
            {
                if(cal2.get(Calendar.MONTH) == Calendar.JANUARY)
                {
                    cal2.set(Calendar.YEAR, cal2.get(Calendar.YEAR)-1);
                    cal2.set(Calendar.MONTH, Calendar.DECEMBER);
                    cal2.set(Calendar.DATE, 31);
                }
                else
                {
                    cal2.set(Calendar.MONTH, cal2.get(Calendar.MONTH)-1);
                    cal2.set(Calendar.DATE, PlaceRecord.getLastDayOfMonth(cal2.get(Calendar.MONTH), cal2.get(Calendar.YEAR)));
                }
            }
            else
            {
                cal2.set(Calendar.DATE, cal2.get(Calendar.DATE)-1);
            }
        }
        if(waitScreen!=null) waitScreen.setText("10%");
        // =========================== This part fills planet day values in planets ===========
        // Get the planet sequence no. according to weekday and init the Planet elements
        int planetSeqNo=0;
        int daySeqNo=0;
        switch(cal2.get(Calendar.DAY_OF_WEEK))
        {
            case Calendar.SUNDAY:
                planetSeqNo = 3;
                daySeqNo=0;
                break;
            case Calendar.MONDAY:
                planetSeqNo = 6;
                daySeqNo=1;
                break;
            case Calendar.TUESDAY:
                planetSeqNo = 2;
                daySeqNo=2;
                break;
            case Calendar.WEDNESDAY:
                planetSeqNo = 5;
                daySeqNo=3;
                break;
            case Calendar.THURSDAY:
                planetSeqNo = 1;
                daySeqNo=4;
                break;
            case Calendar.FRIDAY:
                planetSeqNo = 4;
                daySeqNo=5;
                break;
            case Calendar.SATURDAY:
                planetSeqNo = 0;
                daySeqNo=6;
                break;
        }
        for(int j=0; j<24; j++)
        {
            planets[j] = new Planet(Planet.chaldean[planetSeqNo],0,0,false);
            if(planetSeqNo==6) planetSeqNo=0;
            else planetSeqNo++;
        }
        if(waitScreen!=null) waitScreen.setText("15%");
        //=====================================================================================
        // Now get the new, so formed, date...
        Date date2 = cal2.getTime();
        // Get sunrise and sunset time of the date
        todayRise = currec.getRiseOrSetTime(date2, true);
        long todaySet = currec.getRiseOrSetTime(date2, false);
        // Set the sunrise in the calendar using date
        date2.setTime(todayRise);
        cal2.setTime(date2);
        // Get number of millisec per hour.
        long dayDuration = todaySet-todayRise;
        long milliSecPerHr = (long)Math.floor(dayDuration/12);
        //if(debug) System.out.println("Today rise: "+Planet.formattedTimeString(todayRise, cal3.getTimeZone())+", "+"Today set: "+Planet.formattedTimeString(todaySet, cal3.getTimeZone()));
        if(debug) System.out.println("Millisec per hour: "+milliSecPerHr);
        long tmpTime = cal2.getTime().getTime();
        for(int y=0;y<12;y++)
        {
            planets[y].setStartTime(tmpTime);
            planets[y].setDay(true);
            //if(debug) System.out.println("Calendar="+Planet.getFormattedTime(tmpTime, cal3.getTimeZone()));
            tmpTime += milliSecPerHr;
            planets[y].setEndTime(tmpTime);
            // simultaneously fill all planets array
            allPlanets[y] = planets[y];
        }
        if(waitScreen!=null) waitScreen.setText("20%");

        // Set date to today sunset and the calendar to the date.
        date2.setTime(todaySet);
        cal2.setTime(date2);
        // Get tomorrow day of the year.
        long tomrwRise = currec.getNextDayRiseOrSetTime(date2, true);
        // Get number of millisec per hour
        long nightDuration = tomrwRise-todaySet;
        milliSecPerHr = (long)Math.floor(nightDuration/12);
        if(debug) System.out.println("Today set: "+Planet.formattedTimeString(todaySet, cal2.getTimeZone())+", "+"Tomorrow rise: "+Planet.formattedTimeString(tomrwRise, cal2.getTimeZone()));
        if(debug) System.out.println("Millisec per hour: "+milliSecPerHr);
        tmpTime = cal2.getTime().getTime();
        for(int y=12;y<24;y++)
        {
            planets[y].setStartTime(tmpTime);
            planets[y].setDay(false);
            //if(debug) System.out.println("Calendar="+Planet.getFormattedTime(tmpTime, cal3.getTimeZone()));
            tmpTime += milliSecPerHr;
            planets[y].setEndTime(tmpTime);
            // simultaneously fill all planets array
            allPlanets[y] = planets[y];
        }
        if(waitScreen!=null) waitScreen.setText("25%");
        // Now work with spPlanets
        final double rahuSeq[] = new double[]{0.875, 0.125, 0.75, 0.5, 0.625, 0.375, 0.25};
        final double gulikaSeq[] = new double[]{0.75, 0.625, 0.5, 0.375, 0.25, 0.125, 0};
        final double yamaGSeq[] = new double[]{0.5, 0.375, 0.25, 0.125, 0, 0.75, 0.625};
        for(int z=0; z<6; z++)
        {
            spPlanet[z] = new Planet(Planet.hinduSp[z%3],0,0,z<3);
            if(z<3) milliSecPerHr = (long)Math.floor(dayDuration*0.125);
            else milliSecPerHr = (long)Math.floor(nightDuration*0.125);
//            if(Planet.hinduSp[z%3].equalsIgnoreCase("Rahu"))
            if(z%3==0)
            {
                if(z<3) tmpTime = todayRise+(long)Math.floor(dayDuration*rahuSeq[daySeqNo]);
                else tmpTime = todaySet+(long)Math.floor(nightDuration*rahuSeq[daySeqNo]);
            }
//            else if(Planet.hinduSp[z%3].equalsIgnoreCase("Gulika"))
            else if(z%3==1)
            {
                if(z<3) tmpTime = todayRise+(long)Math.floor(dayDuration*gulikaSeq[daySeqNo]);
                else tmpTime = todaySet+(long)Math.floor(nightDuration*gulikaSeq[daySeqNo]);
            }
//            else if(Planet.hinduSp[z%3].equalsIgnoreCase("YamaG"))
            else if(z%3==2)
            {
                if(z<3) tmpTime = todayRise+(long)Math.floor(dayDuration*yamaGSeq[daySeqNo]);
                else tmpTime = todaySet+(long)Math.floor(nightDuration*yamaGSeq[daySeqNo]);
            }
            spPlanet[z].setStartTime(tmpTime);
            spPlanet[z].setEndTime(tmpTime+milliSecPerHr);
            allPlanets[24+z] = spPlanet[z];
        }
        if(waitScreen!=null) waitScreen.setText("30%");
        // sort the spPlanet array in ascending order of start time
        int noOfComp = spPlanet.length - 1;
        Planet temp;
	for(int a = 0; a < spPlanet.length - 1; ++a)
        {
            for(int b = 0; b < noOfComp; ++b)
            {
                if(spPlanet[b].getStartTime() > spPlanet[b + 1].getStartTime())//changed operator to print in ascending order
                {
                    temp = spPlanet[b];
                    spPlanet[b] = spPlanet[b + 1];
                    spPlanet[b + 1] = temp;
                }
            }
            --noOfComp;
        }
        if(waitScreen!=null) waitScreen.setText("35%");
        // sort the allPlanets array into ascending order of startTime
        noOfComp = allPlanets.length-1;
	for(int a = 0; a < allPlanets.length - 1; ++a)
        {
            for(int b = 0; b < noOfComp; ++b)
            {
                if(allPlanets[b].getStartTime() > allPlanets[b + 1].getStartTime())//changed operator to print in ascending order
                {
                    temp = allPlanets[b];
                    allPlanets[b] = allPlanets[b + 1];
                    allPlanets[b + 1] = temp;
                }
            }
            --noOfComp;
        }
        if(waitScreen!=null) waitScreen.setText("40%");
        //calculations for next day after rise
        daySeqNo = daySeqNo + 1 == 7 ? 0 : daySeqNo + 1;
//        nextDay1stPlanet = new Planet(Planet.getDayLord(daySeqNo, false),planets[planets.length-1].getEndTime(),planets[planets.length-1].getEndTime()+milliSecPerHr,true);
        nextDay1stPlanet = new Planet(Planet.chaldean[planetSeqNo],planets[planets.length-1].getEndTime(),planets[planets.length-1].getEndTime()+milliSecPerHr,true);
        long rTime = tomrwRise+(long)Math.floor(dayDuration*rahuSeq[daySeqNo]);
        long gTime = tomrwRise+(long)Math.floor(dayDuration*gulikaSeq[daySeqNo]);
        long yTime = tomrwRise+(long)Math.floor(dayDuration*yamaGSeq[daySeqNo]);
        long fTime = Math.min(rTime, Math.min(gTime, yTime));
        milliSecPerHr = (long)Math.floor(dayDuration*0.125);
        if(fTime==rTime) nextDay1stSpPlanet = new Planet(Planet.hinduSp[0], rTime, rTime+milliSecPerHr, true);
        else if(fTime==gTime) nextDay1stSpPlanet = new Planet(Planet.hinduSp[1], gTime, gTime+milliSecPerHr, true);
        else if(fTime==yTime) nextDay1stSpPlanet = new Planet(Planet.hinduSp[2], yTime, yTime+milliSecPerHr, true);
        cal2=null;
        date2=null;
        temp=null;
    }

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: itemCommand ">//GEN-BEGIN:|52-getter|0|52-preInit
    /**
     * Returns an initialized instance of itemCommand component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand() {
        if (itemCommand == null) {//GEN-END:|52-getter|0|52-preInit
            // write pre-init user code here
            itemCommand = new Command("Change Place", "Change Place...", Command.SCREEN, 5);//GEN-LINE:|52-getter|1|52-postInit
            // write post-init user code here
        }//GEN-BEGIN:|52-getter|2|
        return itemCommand;
    }
//</editor-fold>//GEN-END:|52-getter|2|
    /**
     * Returns an initialized instance of itemCommand5 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand5() {
        if (itemCommand5 == null) {
            itemCommand5 = new Command("Hours List", "All Hours List", startupMode==MainScreen.LIST ? Command.BACK : Command.SCREEN, 2);
        }
        return itemCommand5;
    }
    /**
     * Returns an initialized instance of itemCommand6 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand6() {
        if (itemCommand6 == null) {
            itemCommand6 = new Command("Toggle Text", "Toggle Text", Command.SCREEN, 3);
        }
        return itemCommand6;
    }
    /**
     * Returns an initialized instance of itemCommand7 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand7() {
        if (itemCommand7 == null) {
            itemCommand7 = new Command("Toggle Planets", "Toggle Hindu Planets", Command.SCREEN, 4);
        }
        return itemCommand7;
    }
    /**
     * Returns an initialized instance of itemCommand8 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand8() {
        if (itemCommand8 == null) {
            itemCommand8 = new Command("Settings", "Settings...", Command.SCREEN, 7);
        }
        return itemCommand8;
    }
    /**
     * Returns an initialized instance of itemCommand9 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand9() {
        if (itemCommand9 == null) {
            itemCommand9 = new Command("Change Date", "Change Date...", Command.SCREEN, 6);
        }
        return itemCommand9;
    }
    /**
     * Returns an initialized instance of itemCommand11 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand11() {
        if (itemCommand11 == null) {
            itemCommand11 = new Command("Help", "Help", Command.HELP, 8);
        }
        return itemCommand11;
    }
    /**
     * Returns an initialized instance of itemCommand12 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand12() {
        if (itemCommand12 == null) {
            itemCommand12 = new Command("About", "About", Command.HELP, 9);
        }
        return itemCommand12;
    }
    /**
     * Returns an initialized instance of itemCommand13 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand13() {
        if (itemCommand13 == null) {
            itemCommand13 = new Command("Reset App", "Reset App", Command.SCREEN, 10);
        }
        return itemCommand13;
    }

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: exitCommand ">//GEN-BEGIN:|54-getter|0|54-preInit
    /**
     * Returns an initialized instance of exitCommand component.
     *
     * @return the initialized component instance
     */
    public Command getExitCommand() {
        if (exitCommand == null) {//GEN-END:|54-getter|0|54-preInit
            // write pre-init user code here
            exitCommand = new Command("Exit", Command.EXIT, 1);//GEN-LINE:|54-getter|1|54-postInit
            // write post-init user code here
        }//GEN-BEGIN:|54-getter|2|
        return exitCommand;
    }
//</editor-fold>//GEN-END:|54-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: textField4 ">//GEN-BEGIN:|61-getter|0|61-preInit
    /**
     * Returns an initialized instance of textField4 component.
     *
     * @return the initialized component instance
     */
    public TextField getTextField4() {
        if (textField4 == null) {//GEN-END:|61-getter|0|61-preInit
            // write pre-init user code here
            textField4 = new TextField("Degree(s)", emptyStr, 2, TextField.NUMERIC);//GEN-BEGIN:|61-getter|1|61-postInit
            textField4.setLayout(ImageItem.LAYOUT_DEFAULT);//GEN-END:|61-getter|1|61-postInit
            // write post-init user code here
        }//GEN-BEGIN:|61-getter|2|
        return textField4;
    }
//</editor-fold>//GEN-END:|61-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: textField5 ">//GEN-BEGIN:|62-getter|0|62-preInit
    /**
     * Returns an initialized instance of textField5 component.
     *
     * @return the initialized component instance
     */
    public TextField getTextField5() {
        if (textField5 == null) {//GEN-END:|62-getter|0|62-preInit
            // write pre-init user code here
            textField5 = new TextField("Degree(s)", emptyStr, 2, TextField.NUMERIC);//GEN-LINE:|62-getter|1|62-postInit
            // write post-init user code here
        }//GEN-BEGIN:|62-getter|2|
        return textField5;
    }
//</editor-fold>//GEN-END:|62-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: alert ">//GEN-BEGIN:|65-getter|0|65-preInit
    /**
     * Returns an initialized instance of alert component.
     *
     * @return the initialized component instance
     */
    public Alert getAlert() {
        if (alert == null) {//GEN-END:|65-getter|0|65-preInit
            // write pre-init user code here
            alert = new Alert(null);//GEN-BEGIN:|65-getter|1|65-postInit
            alert.setTimeout(Alert.FOREVER);//GEN-END:|65-getter|1|65-postInit
            // write post-init user code here
        }//GEN-BEGIN:|65-getter|2|
        return alert;
    }
//</editor-fold>//GEN-END:|65-getter|2|

    /**
     * Returns an initialized instance of alert component with the given parameters.
     * @param alertTitle A <code>String</code> representing the title for the <code>Alert</code>.
     * @param alertMessage A <code>String</code> representing the message content for the <code>Alert</code>.
     * @param alertType A <code>AlertType</code> object representing the type for the <code>Alert</code>.
     * @return the initialized component instance.
     */
    public Alert getAlert(String alertTitle, String alertMessage, AlertType alertType, int timeOut) {
        if (alert == null) {
            alert = new Alert(alertTitle, alertMessage, null, alertType);
            alert.setTimeout(timeOut);
        } else {
            alert.setTitle(alertTitle);
            alert.setString(alertMessage);
            alert.setType(alertType);
            alert.setTimeout(timeOut);
        }
        return alert;
    }

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: placesList ">//GEN-BEGIN:|67-getter|0|67-preInit
    /**
     * Returns an initialized instance of placesList component.
     *
     * @return the initialized component instance
     */
    public List getPlacesList() {
        if (placesList == null) {//GEN-END:|67-getter|0|67-preInit
            // write pre-init user code here
            placesList = new List("Places List", Choice.IMPLICIT);//GEN-BEGIN:|67-getter|1|67-postInit
            placesList.addCommand(getItemCommand1());
            placesList.addCommand(getBackCommand());
            placesList.addCommand(getItemCommand2());
            placesList.addCommand(getItemCommand3());
            placesList.addCommand(getItemCommand4());
            placesList.addCommand(getItemCommand0());
            placesList.setCommandListener(this);//GEN-END:|67-getter|1|67-postInit
            // write post-init user code here
            placesList.append("Search", Planet.getSearchIcon());
            int n=placeDatabase.getPlacesCount();
            for(int i=0; i<n; i++)
            {
                placesList.append(placeDatabase.getRecord(i).place_name, null);
            }
        }//GEN-BEGIN:|67-getter|2|
        return placesList;
    }
//</editor-fold>//GEN-END:|67-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Method: placesListAction ">//GEN-BEGIN:|67-action|0|67-preAction
    /**
     * Performs an action assigned to the selected list element in the
     * placesList component.
     */
    public void placesListAction() {//GEN-END:|67-action|0|67-preAction
        // enter pre-action user code here
        String __selectedString = getPlacesList().getString(getPlacesList().getSelectedIndex());//GEN-LINE:|67-action|1|67-postAction
        // enter post-action user code here
        if(debug) System.out.println("Selected place="+__selectedString);
        if(__selectedString.equals("Search"))
        {
            switchDisplayable(null, getSearchCitiesForm());
            return;
        }
        PlaceRecord plr = placeDatabase.getRecord(__selectedString);
        placeDatabase.setDefaultRecord(plr);
        cal.setTimeZone(plr.getTimezone());
//        cal = Calendar.getInstance(plr.getTimezone());
        startFormUpdateSignal = true;
        mainListUpdateSignal = true;
        switchDisplayable(null, getWaitScreen());
    }//GEN-BEGIN:|67-action|2|
//</editor-fold>//GEN-END:|67-action|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: backCommand ">//GEN-BEGIN:|71-getter|0|71-preInit
    /**
     * Returns an initialized instance of backCommand component.
     *
     * @return the initialized component instance
     */
    public Command getBackCommand() {
        if (backCommand == null) {//GEN-END:|71-getter|0|71-preInit
            // write pre-init user code here
            backCommand = new Command("Back", "Back", Command.BACK, 1);//GEN-LINE:|71-getter|1|71-postInit
            // write post-init user code here
        }//GEN-BEGIN:|71-getter|2|
        return backCommand;
    }
//</editor-fold>//GEN-END:|71-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: itemCommand1 ">//GEN-BEGIN:|74-getter|0|74-preInit
    /**
     * Returns an initialized instance of itemCommand1 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand1() {
        if (itemCommand1 == null) {//GEN-END:|74-getter|0|74-preInit
            // write pre-init user code here
            itemCommand1 = new Command("Add", "Add new place", Command.SCREEN, 3);//GEN-LINE:|74-getter|1|74-postInit
            // write post-init user code here
        }//GEN-BEGIN:|74-getter|2|
        return itemCommand1;
    }
//</editor-fold>//GEN-END:|74-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: itemCommand2 ">//GEN-BEGIN:|76-getter|0|76-preInit
    /**
     * Returns an initialized instance of itemCommand2 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand2() {
        if (itemCommand2 == null) {//GEN-END:|76-getter|0|76-preInit
            // write pre-init user code here
            itemCommand2 = new Command("Select", "Set as default", Command.SCREEN, 2);//GEN-LINE:|76-getter|1|76-postInit
            // write post-init user code here
        }//GEN-BEGIN:|76-getter|2|
        return itemCommand2;
    }
//</editor-fold>//GEN-END:|76-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: itemCommand3 ">//GEN-BEGIN:|81-getter|0|81-preInit
    /**
     * Returns an initialized instance of itemCommand3 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand3() {
        if (itemCommand3 == null) {//GEN-END:|81-getter|0|81-preInit
            // write pre-init user code here
            itemCommand3 = new Command("Edit", "Edit this place", Command.SCREEN, 5);//GEN-LINE:|81-getter|1|81-postInit
            // write post-init user code here
        }//GEN-BEGIN:|81-getter|2|
        return itemCommand3;
    }
//</editor-fold>//GEN-END:|81-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: itemCommand4 ">//GEN-BEGIN:|83-getter|0|83-preInit
    /**
     * Returns an initialized instance of itemCommand4 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand4() {
        if (itemCommand4 == null) {//GEN-END:|83-getter|0|83-preInit
            // write pre-init user code here
            itemCommand4 = new Command("Remove", "Remove this place", Command.SCREEN, 6);//GEN-LINE:|83-getter|1|83-postInit
            // write post-init user code here
        }//GEN-BEGIN:|83-getter|2|
        return itemCommand4;
    }
//</editor-fold>//GEN-END:|83-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: backCommand1 ">//GEN-BEGIN:|119-getter|0|119-preInit
    /**
     * Returns an initialized instance of backCommand1 component.
     *
     * @return the initialized component instance
     */
    public Command getBackCommand1() {
        if (backCommand1 == null) {//GEN-END:|119-getter|0|119-preInit
            // write pre-init user code here
            backCommand1 = new Command("Screen", "Screen", (startupMode == MainScreen.LIST ? Command.SCREEN : Command.BACK), 0);//GEN-LINE:|119-getter|1|119-postInit
            // write post-init user code here
        }//GEN-BEGIN:|119-getter|2|
        return backCommand1;
    }
//</editor-fold>//GEN-END:|119-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: ticker ">//GEN-BEGIN:|126-getter|0|126-preInit
    /**
     * Returns an initialized instance of ticker component.
     *
     * @return the initialized component instance
     */
    public Ticker getTicker() {
        if (ticker == null) {//GEN-END:|126-getter|0|126-preInit
            // write pre-init user code here
            ticker = new Ticker(emptyStr);//GEN-LINE:|126-getter|1|126-postInit
            // write post-init user code here
        }//GEN-BEGIN:|126-getter|2|
        return ticker;
    }
//</editor-fold>//GEN-END:|126-getter|2|

    /**
     * Changes the contents of mainForm component.
     */
    private synchronized void updateMainList(PlaceRecord rec, boolean showSymbol, boolean textInImg, boolean textInList, boolean textForCurPlanets) {
        if (planetsList != null) {
            planetsList.deleteAll();
            if(debug) System.out.println("Main list is not null");
            ticker.setString(rec.place_name
                    +commaStr+Planet.getFormattedTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false)+" Hours"
                    +commaStr+Planet.getFormattedDate(cal.get(Calendar.DATE),cal.get(Calendar.MONTH),cal.get(Calendar.YEAR)));
            if(debug) System.out.println("Place name is "+rec.place_name);
            String dystr = "Day of "+planets[0].getName();
            planetsList.setTitle(dystr);
            TimeZone tz = rec.getTimezone();
            thl = getThisHourLord();
            nhl = getNextHourLord(thl);
            spl = getSpecialPlanetNearby(true);
            String tmp;
            // code for getting list font
            planetsList.append(dystr, null);
            Font listFont = planetsList.getFont(0);
            planetsList.delete(0);
            // got the font. Now calc max string width with generally widest alphabets
            int strwid = listFont.stringWidth("88:88 - 88:88");
            int imageWid = getDisplay().getBestImageWidth(Display.LIST_ELEMENT);
            int imageHit = getDisplay().getBestImageHeight(Display.LIST_ELEMENT);
            // get the width of the area of list element excluding the pic
            int wid = planetsList.getWidth()-imageWid; // 48 is the width of list image
            // declare a boolean containing the greater of the two
            boolean widIsMore = wid > strwid;
            if(debug) System.out.println("updateMainList(), thisLord: "+thl.getName());
            int sel=0;
            if(waitScreen!=null) waitScreen.setText("75%");
            Image hrs[] = Planet.createImagesForList(allPlanets, imageWid, imageHit, thl, spl, showSymbol, textInImg, textForCurPlanets);
            if(waitScreen!=null) waitScreen.setText("90%");
            String rk="(Rahu kaal)";
            String gk="(Gulika kaal)";
            String yk="(Yamakantaka)";
            char newLine='\n';
            char spaceChar=' ';
            char leftBrace='(';
            String clStr=" hour)";
            String hiphen=" -";
            StringBuffer buffer1=new StringBuffer(30);
            for(int i=0;i<30;i++)
            {
                buffer1.append(spaceChar);
                buffer1.append(Planet.getFormattedTime(allPlanets[i].getEndTime(), tz, false));
                tmp = allPlanets[i].getName();
                if(widIsMore) buffer1.append(newLine);
                else buffer1.append(spaceChar);
                if(textInList & !textForCurPlanets)
                {
                    if(tmp.equalsIgnoreCase(Planet.hinduSp[0])) buffer1.append(rk);
                    else if(tmp.equalsIgnoreCase(Planet.hinduSp[1])) buffer1.append(gk);
                    else if(tmp.equalsIgnoreCase(Planet.hinduSp[2])) buffer1.append(yk);
                    else
                    {
                        buffer1.append(leftBrace);
                        buffer1.append(tmp);
                        buffer1.append(clStr);
                    }
                }
                if(thl.equals(allPlanets[i]) || spl != null && spl.equals(allPlanets[i]))
                {
                    if(textInList & textForCurPlanets)
                    {
                        if(tmp.equalsIgnoreCase(Planet.hinduSp[0])) buffer1.append(rk);
                        else if(tmp.equalsIgnoreCase(Planet.hinduSp[1])) buffer1.append(gk);
                        else if(tmp.equalsIgnoreCase(Planet.hinduSp[2])) buffer1.append(yk);
                        else
                        {
                            buffer1.append(leftBrace);
                            buffer1.append(tmp);
                            buffer1.append(clStr);
                        }
                    }
                    if(debug) System.out.println("updateMainList(): Selection!");
                    if(sel==0) sel = i;
                }
                if(!widIsMore) buffer1.insert(0, newLine);
                buffer1.insert(0, hiphen);
                buffer1.insert(0, Planet.getFormattedTime(allPlanets[i].getStartTime(), tz, false));
                planetsList.append(buffer1.toString(), hrs[i]);
                buffer1.setLength(0);
            }
            buffer1=null;
            if(debug) System.out.print("updateMainList().selection="+sel);

            if(sel==29) planetsList.setSelectedIndex(sel, true);
            else
            {
                planetsList.setSelectedIndex(sel+1, true);
                planetsList.setSelectedIndex(sel, true);
            }
            if(debug) System.out.println("updateMainList(): Completed!");
        }
    }

    public void displayPlacesList()
    {
        switchDisplayable(null, getPlacesList());
        placesList.setSelectedIndex(placeDatabase.getDefaultRecordIndex()+1, true);
    }

    public void displaySettingsForm()
    {
        switchDisplayable(null, getSettingsForm());
        if(startupMode!=MainScreen.LIST) updateSettingsForm(false, screenMode, listMode, sets.isFullScreen(), animation);
        else if(startupMode==MainScreen.LIST) updateSettingsForm(true, mainScreen.getLastImageMode(), listMode, sets.isFullScreen(), animation); // as this is invoked from list mode (16) which is none of the main screen modes
        if(debug)  System.out.println("Last image mode= "+mainScreen.getLastImageMode());
    }

    public void displayPlanetAlert(Planet alertPlanet)
    {
        String temp = alertPlanet.getName();
        switchDisplayable(null, getAlert(temp.equalsIgnoreCase("yamag")?"Yamakantaka":temp, Planet.getProperty(temp.toLowerCase()), AlertType.INFO, Alert.FOREVER));
    }

    public void displayAboutAlert()
    {
        String temp = "About";
        switchDisplayable(null, getAlert(temp, "Application: PlanetHour. \nVersion: 1.0. \nDeveloped by: Sounak Choudhury. \nCopyright (c) 2013 Sounak Choudhury. For more details please visit www.sounaks.com", AlertType.INFO, Alert.FOREVER));
    }

    public void displayHelpAlert()
    {
        String temp = "Help";
        String hlpStr = "Press and hold down-arrow to show on screen keyboard. In touch screen you can swap downwards to get on screen keyboard. Keys:\n LEFT=Reduce text size, \n RIGHT=Increase text size, \n UP=Text scroll up, \n DOWN=Text scroll down, \n 1 = About day planet, \n 2 = About hour planet, \n 3 = About next/hindu planet, \n 4 = Change date, \n 5 = Toggle animation, \n 6 = Change place, \n 7 = Toggle text, \n 8 = Toggle hindu planet, \n 9 = Switch to list mode, \n * = Help screen, \n # = Settings, \n 0 = Exit";
        switchDisplayable(null, getAlert(temp, hlpStr, AlertType.INFO, Alert.FOREVER));
    }

//<editor-fold defaultstate="collapsed" desc=" Generated Method: planetsListAction ">//GEN-BEGIN:|130-action|0|130-preAction
    /**
     * Performs an action assigned to the selected list element in the
     * planetsList component.
     */
    public void planetsListAction() {//GEN-END:|130-action|0|130-preAction
        // enter pre-action user code here
        String __selectedString = planetsList.getString(planetsList.getSelectedIndex());//GEN-LINE:|130-action|1|130-postAction
        // enter post-action user code here
        int index = planetsList.getSelectedIndex();
        displayPlanetAlert(allPlanets[index]);
        if(debug) System.out.println(__selectedString);
    }//GEN-BEGIN:|130-action|2|
//</editor-fold>//GEN-END:|130-action|2|

public SimpleCancellableTask getTask()
{
    if(task != null)
    {
        if(debug) System.out.println("Start form: "+startFormUpdateSignal+", Main list: "+mainListUpdateSignal);
        uiup = new UIUpdater(startFormUpdateSignal, mainListUpdateSignal);
        task.setExecutable(uiup);
        return task;
    }
    return null;
}

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: waitScreen ">//GEN-BEGIN:|141-getter|0|141-preInit
    /**
     * Returns an initialized instance of waitScreen component.
     *
     * @return the initialized component instance
     */
    public WaitScreen getWaitScreen() {
        if (waitScreen == null) {//GEN-END:|141-getter|0|141-preInit
            // write pre-init user code here
//            if(oneSecThread!=null && oneSecThread.isAlive()) oneSecThread.interrupt();
            waitScreen = new WaitScreen(getDisplay());//GEN-BEGIN:|141-getter|1|141-postInit
            waitScreen.setTitle(title);
            waitScreen.setCommandListener(this);
            waitScreen.setFullScreenMode(fullScreen);
            waitScreen.setImage(getImage7());
            waitScreen.setText(emptyStr);
            waitScreen.setTextFont(getFont2());
            waitScreen.setTask(getTask());//GEN-END:|141-getter|1|141-postInit
            // write post-init user code here
            DefaultColorSchema userColorSchema = new DefaultColorSchema();
            userColorSchema.setFGColor(0xffffffff);
            userColorSchema.setBGColor(0x00000000);
            waitScreen.setColorSchema(userColorSchema);
//            if(oneSecThread!=null && oneSecThread.isAlive()) oneSecThread.interrupt();
        }//GEN-BEGIN:|141-getter|2|
        return waitScreen;
    }
//</editor-fold>//GEN-END:|141-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: image7 ">//GEN-BEGIN:|148-getter|0|148-preInit
    /**
     * Returns an initialized instance of image7 component.
     *
     * @return the initialized component instance
     */
    public Image getImage7() {
        if (image7 == null) {//GEN-END:|148-getter|0|148-preInit
            // write pre-init user code here
            image7 = Image.createImage(1, 1);//GEN-LINE:|148-getter|1|148-postInit
            // write post-init user code here
            try {
                image7 = Image.createImage("/hg.png");
            } catch (java.io.IOException e) {
                if(debug) System.out.println("Error loading hour-glass image \"hg.png\" "+e.getMessage());
            }
            int wsWidth = waitScreen.getWidth();
            int wsHeight = waitScreen.getHeight();
            int hgWidth = image7.getWidth();
            int hgHeight = image7.getHeight();
            // the final width and height of mutable should be >= image7 width and height
            wsWidth = hgWidth>wsWidth ? hgWidth : wsWidth;
            wsHeight = hgHeight > wsHeight ? hgHeight : wsHeight;
            Image starField = Planet.getImageStar();
            Image mutable = Image.createImage(wsWidth, wsHeight);
            Graphics g=mutable.getGraphics();
            for(int i1 = 0; i1 < (int)Math.ceil(wsHeight); i1++)
            {
                for(int j1 = 0; j1 < (int)Math.ceil(wsWidth); j1++)
                    g.drawImage(starField, j1 * starField.getWidth(), i1 * starField.getHeight(), Graphics.TOP|Graphics.LEFT);
            }
            g.drawImage(image7, Math.abs(wsWidth-hgWidth)/2, Math.abs(wsHeight-hgHeight)/2, Graphics.TOP | Graphics.LEFT);
            image7 = Image.createImage(mutable);
        }//GEN-BEGIN:|148-getter|2|
        return image7;
    }
//</editor-fold>//GEN-END:|148-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: settingsForm ">//GEN-BEGIN:|151-getter|0|151-preInit
    /**
     * Returns an initialized instance of settingsForm component.
     *
     * @return the initialized component instance
     */
    public Form getSettingsForm() {
        if (settingsForm == null) {//GEN-END:|151-getter|0|151-preInit
            // write pre-init user code here
            settingsForm = new Form("Settings", new Item[]{getWallpaperChoices(), getListChoices(), getStartupChoice()});//GEN-BEGIN:|151-getter|1|151-postInit
            settingsForm.setTicker(getTicker());
            settingsForm.addCommand(getOkCommand1());
            settingsForm.addCommand(getBackCommand());
            settingsForm.setCommandListener(this);//GEN-END:|151-getter|1|151-postInit
            // write post-init user code here
        }//GEN-BEGIN:|151-getter|2|
        return settingsForm;
    }
//</editor-fold>//GEN-END:|151-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: wallpaperChoices ">//GEN-BEGIN:|153-getter|0|153-preInit
    /**
     * Returns an initialized instance of wallpaperChoices component.
     *
     * @return the initialized component instance
     */
    public ChoiceGroup getWallpaperChoices() {
        if (wallpaperChoices == null) {//GEN-END:|153-getter|0|153-preInit
            // write pre-init user code here
            wallpaperChoices = new ChoiceGroup("Main Screen (check=show)", Choice.MULTIPLE);//GEN-BEGIN:|153-getter|1|153-postInit
            wallpaperChoices.append("Planet description", null);
            wallpaperChoices.append("Hindu planet", null);
            wallpaperChoices.append("Animation On / Off", null);
            wallpaperChoices.setLayout(ImageItem.LAYOUT_DEFAULT);
            wallpaperChoices.setFitPolicy(Choice.TEXT_WRAP_ON);
            wallpaperChoices.setSelectedFlags(new boolean[]{false, false, false});
            wallpaperChoices.setPreferredSize(-1, -1);
            wallpaperChoices.setFont(0, getFont2());
            wallpaperChoices.setFont(1, getFont2());
            wallpaperChoices.setFont(2, getFont2());//GEN-END:|153-getter|1|153-postInit
            // write post-init user code here
        }//GEN-BEGIN:|153-getter|2|
        return wallpaperChoices;
    }
//</editor-fold>//GEN-END:|153-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: listChoices ">//GEN-BEGIN:|156-getter|0|156-preInit
    /**
     * Returns an initialized instance of listChoices component.
     *
     * @return the initialized component instance
     */
    public ChoiceGroup getListChoices() {
        if (listChoices == null) {//GEN-END:|156-getter|0|156-preInit
            // write pre-init user code here
            listChoices = new ChoiceGroup("Planet List (check=show)", Choice.MULTIPLE);//GEN-BEGIN:|156-getter|1|156-postInit
            listChoices.append("Planet glyph/image", null);
            listChoices.append("Planet name in image", null);
            listChoices.append("Planet name in list", null);
            listChoices.append("^ for current time only", null);
            listChoices.setLayout(ImageItem.LAYOUT_DEFAULT);
            listChoices.setFitPolicy(Choice.TEXT_WRAP_ON);
            listChoices.setSelectedFlags(new boolean[]{false, false, false, false});
            listChoices.setPreferredSize(-1, -1);
            listChoices.setFont(0, getFont2());
            listChoices.setFont(1, getFont2());
            listChoices.setFont(2, getFont2());
            listChoices.setFont(3, getFont2());//GEN-END:|156-getter|1|156-postInit
            // write post-init user code here
        }//GEN-BEGIN:|156-getter|2|
        return listChoices;
    }
//</editor-fold>//GEN-END:|156-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: okCommand1 ">//GEN-BEGIN:|171-getter|0|171-preInit
    /**
     * Returns an initialized instance of okCommand1 component.
     *
     * @return the initialized component instance
     */
    public Command getOkCommand1() {
        if (okCommand1 == null) {//GEN-END:|171-getter|0|171-preInit
            // write pre-init user code here
            okCommand1 = new Command("Ok", Command.OK, 0);//GEN-LINE:|171-getter|1|171-postInit
            // write post-init user code here
        }//GEN-BEGIN:|171-getter|2|
        return okCommand1;
    }
//</editor-fold>//GEN-END:|171-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: startupChoice ">//GEN-BEGIN:|174-getter|0|174-preInit
    /**
     * Returns an initialized instance of startupChoice component.
     *
     * @return the initialized component instance
     */
    public ChoiceGroup getStartupChoice() {
        if (startupChoice == null) {//GEN-END:|174-getter|0|174-preInit
            // write pre-init user code here
            startupChoice = new ChoiceGroup("App Startup", Choice.MULTIPLE);//GEN-BEGIN:|174-getter|1|174-postInit
            startupChoice.append("Fullscreen mode On", null);
            startupChoice.append("Start in \"Hours list\"", null);
            startupChoice.setLayout(ImageItem.LAYOUT_LEFT | Item.LAYOUT_TOP | Item.LAYOUT_VCENTER | Item.LAYOUT_VEXPAND | Item.LAYOUT_2);
            startupChoice.setFitPolicy(Choice.TEXT_WRAP_ON);
            startupChoice.setSelectedFlags(new boolean[]{false, false});
            startupChoice.setFont(0, getFont2());
            startupChoice.setFont(1, getFont2());//GEN-END:|174-getter|1|174-postInit
            // write post-init user code here
        }//GEN-BEGIN:|174-getter|2|
        return startupChoice;
    }
//</editor-fold>//GEN-END:|174-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: timeForm ">//GEN-BEGIN:|178-getter|0|178-preInit
    /**
     * Returns an initialized instance of timeForm component.
     *
     * @return the initialized component instance
     */
    public Form getTimeForm() {
        if (timeForm == null) {//GEN-END:|178-getter|0|178-preInit
            // write pre-init user code here
            timeForm = new Form("Change Date", new Item[]{getDateField(), getStringItem()});//GEN-BEGIN:|178-getter|1|178-postInit
            timeForm.addCommand(getOkCommand1());
            timeForm.addCommand(getCancelCommand());
            timeForm.setCommandListener(this);//GEN-END:|178-getter|1|178-postInit
            // write post-init user code here
        }//GEN-BEGIN:|178-getter|2|
        return timeForm;
    }
//</editor-fold>//GEN-END:|178-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: dateField ">//GEN-BEGIN:|179-getter|0|179-preInit
    /**
     * Returns an initialized instance of dateField component.
     *
     * @return the initialized component instance
     */
    public DateField getDateField() {
        if (dateField == null) {//GEN-END:|179-getter|0|179-preInit
            // write pre-init user code here
            dateField = new DateField("Enter New Date:", DateField.DATE, cal.getTimeZone());//GEN-BEGIN:|179-getter|1|179-postInit
            dateField.setDate(cal.getTime());//GEN-END:|179-getter|1|179-postInit
            // write post-init user code here
        }//GEN-BEGIN:|179-getter|2|
        return dateField;
    }
//</editor-fold>//GEN-END:|179-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: stringItem ">//GEN-BEGIN:|182-getter|0|182-preInit
    /**
     * Returns an initialized instance of stringItem component.
     *
     * @return the initialized component instance
     */
    public StringItem getStringItem() {
        if (stringItem == null) {//GEN-END:|182-getter|0|182-preInit
            // write pre-init user code here
            stringItem = new StringItem("Today:", Planet.formattedTimeString(System.currentTimeMillis(), placeDatabase.getDefaultRecord().getTimezone()), Item.PLAIN);//GEN-LINE:|182-getter|1|182-postInit
            // write post-init user code here
        }//GEN-BEGIN:|182-getter|2|
        return stringItem;
    }
//</editor-fold>//GEN-END:|182-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: font2 ">//GEN-BEGIN:|184-getter|0|184-preInit
    /**
     * Returns an initialized instance of font2 component.
     *
     * @return the initialized component instance
     */
    public Font getFont2() {
        if (font2 == null) {//GEN-END:|184-getter|0|184-preInit
            // write pre-init user code here
            font2 = Font.getFont(Font.FACE_PROPORTIONAL, Font.STYLE_PLAIN, Font.SIZE_MEDIUM);//GEN-LINE:|184-getter|1|184-postInit
            // write post-init user code here
        }//GEN-BEGIN:|184-getter|2|
        return font2;
    }
//</editor-fold>//GEN-END:|184-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: destroyAlert ">//GEN-BEGIN:|186-getter|0|186-preInit
    /**
     * Returns an initialized instance of destroyAlert component.
     *
     * @return the initialized component instance
     */
    public Alert getDestroyAlert() {
        if (destroyAlert == null) {//GEN-END:|186-getter|0|186-preInit
            // write pre-init user code here
            destroyAlert = new Alert("Reset", "Warning! this will permanently remove all the places and settings you have saved in this app. On next startup, only the location \"New Delhi\" and the default settings will be available. The app needs to be shutdown. You have to manually re-start the app. Continue?", null, AlertType.WARNING);//GEN-BEGIN:|186-getter|1|186-postInit
            destroyAlert.addCommand(getDestroyCommand());
            destroyAlert.addCommand(getCancelDestroyCmd());
            destroyAlert.setCommandListener(this);
            destroyAlert.setTimeout(Alert.FOREVER);//GEN-END:|186-getter|1|186-postInit
            // write post-init user code here
        }//GEN-BEGIN:|186-getter|2|
        return destroyAlert;
    }
//</editor-fold>//GEN-END:|186-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: destroyCommand ">//GEN-BEGIN:|187-getter|0|187-preInit
    /**
     * Returns an initialized instance of destroyCommand component.
     *
     * @return the initialized component instance
     */
    public Command getDestroyCommand() {
        if (destroyCommand == null) {//GEN-END:|187-getter|0|187-preInit
            // write pre-init user code here
            destroyCommand = new Command("Ok", "Ok", Command.EXIT, 0);//GEN-LINE:|187-getter|1|187-postInit
            // write post-init user code here
        }//GEN-BEGIN:|187-getter|2|
        return destroyCommand;
    }
//</editor-fold>//GEN-END:|187-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: cancelDestroyCmd ">//GEN-BEGIN:|189-getter|0|189-preInit
    /**
     * Returns an initialized instance of cancelDestroyCmd component.
     *
     * @return the initialized component instance
     */
    public Command getCancelDestroyCmd() {
        if (cancelDestroyCmd == null) {//GEN-END:|189-getter|0|189-preInit
            // write pre-init user code here
            cancelDestroyCmd = new Command("Cancel", Command.CANCEL, 0);//GEN-LINE:|189-getter|1|189-postInit
            // write post-init user code here
        }//GEN-BEGIN:|189-getter|2|
        return cancelDestroyCmd;
    }
//</editor-fold>//GEN-END:|189-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: itemCommand0 ">//GEN-BEGIN:|191-getter|0|191-preInit
    /**
     * Returns an initialized instance of itemCommand0 component.
     *
     * @return the initialized component instance
     */
    public Command getItemCommand0() {
        if (itemCommand0 == null) {//GEN-END:|191-getter|0|191-preInit
            // write pre-init user code here
            itemCommand0 = new Command("Search", "Search...", Command.SCREEN, 4);//GEN-LINE:|191-getter|1|191-postInit
            // write post-init user code here
        }//GEN-BEGIN:|191-getter|2|
        return itemCommand0;
    }
//</editor-fold>//GEN-END:|191-getter|2|


    public void choiceGroupAction() {
        final String __selectedString = getChoiceGroup2().getString(getChoiceGroup2().getSelectedIndex());
        if(__selectedString.equals("Atleast 3 characters required")) return;
        if(debug) System.out.println(__selectedString);
        if(debug) System.out.println(StringResources.getCity(__selectedString));
        final PlaceRecord plr = new PlaceRecord(StringResources.getCity(__selectedString));
        String errorOccured = emptyStr;
        try {
            placeDatabase.addPlace(plr);
            placesList.append(plr.place_name, null);
        } catch (RecordStoreNotOpenException ex) {
            errorOccured=ex.getMessage();
        } catch (RecordStoreFullException ex) {
            errorOccured=ex.getMessage();
        } catch (RecordStoreException ex) {
            errorOccured=ex.getMessage();
        } finally {
            if(errorOccured.equals(emptyStr))
            {
                switchDisplayable(getAlert("Place Added", "Place "+plr.place_name+(" is added successfully"), AlertType.CONFIRMATION, 3000), getPlacesList());
                if(placesList.isShown()) placesList.setSelectedIndex(placeDatabase.getDefaultRecordIndex(), true);
            }
            else
            {
                if(debug) System.out.println("Place Form: Error: "+errorOccured);
                switchDisplayable(getAlert("Failed", errorOccured, AlertType.ERROR, 7000), getPlacesList());
            }
            alert=null;
        }        
    }
    
//<editor-fold defaultstate="collapsed" desc=" Generated Getter: searchCitiesForm ">//GEN-BEGIN:|202-getter|0|202-preInit
    /**
     * Returns an initialized instance of searchCitiesForm component.
     *
     * @return the initialized component instance
     */
    public Form getSearchCitiesForm() {
        if (searchCitiesForm == null) {//GEN-END:|202-getter|0|202-preInit
            // write pre-init user code here
            searchCitiesForm = new Form("Available Places", new Item[]{getTextField6(), getChoiceGroup2()});//GEN-BEGIN:|202-getter|1|202-postInit
            searchCitiesForm.addCommand(getCancelCommand());
            searchCitiesForm.addCommand(getOkCommand());
            searchCitiesForm.setCommandListener(this);//GEN-END:|202-getter|1|202-postInit
            // write post-init user code here
            searchCitiesForm.setItemStateListener(this);
        }//GEN-BEGIN:|202-getter|2|
        return searchCitiesForm;
    }
//</editor-fold>//GEN-END:|202-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: textField6 ">//GEN-BEGIN:|203-getter|0|203-preInit
    /**
     * Returns an initialized instance of textField6 component.
     *
     * @return the initialized component instance
     */
    public TextField getTextField6() {
        if (textField6 == null) {//GEN-END:|203-getter|0|203-preInit
            // write pre-init user code here
            textField6 = new TextField("Search:", null, 32, TextField.ANY);//GEN-LINE:|203-getter|1|203-postInit
            // write post-init user code here
        }//GEN-BEGIN:|203-getter|2|
        return textField6;
    }
//</editor-fold>//GEN-END:|203-getter|2|

//<editor-fold defaultstate="collapsed" desc=" Generated Getter: choiceGroup2 ">//GEN-BEGIN:|218-getter|0|218-preInit
    /**
     * Returns an initialized instance of choiceGroup2 component.
     *
     * @return the initialized component instance
     */
    public ChoiceGroup getChoiceGroup2() {
        if (choiceGroup2 == null) {//GEN-END:|218-getter|0|218-preInit
            // write pre-init user code here
            choiceGroup2 = new ChoiceGroup("", Choice.EXCLUSIVE);//GEN-BEGIN:|218-getter|1|218-postInit
            choiceGroup2.append("Atleast 3 characters required", null);
            choiceGroup2.setFitPolicy(Choice.TEXT_WRAP_ON);
            choiceGroup2.setSelectedFlags(new boolean[]{true});//GEN-END:|218-getter|1|218-postInit
            // write post-init user code here
        }//GEN-BEGIN:|218-getter|2|
        return choiceGroup2;
    }
//</editor-fold>//GEN-END:|218-getter|2|

    /**
     * Returns a display instance.
     *
     * @return the display instance.
     */
    public Display getDisplay() {
        return Display.getDisplay(this);
    }

    /**
     * Exits MIDlet.
     */
    public void exitMIDlet() {
        switchDisplayable(null, null);
        destroyApp(true);
        if(deleteTrigger) try {
            RecordStore.deleteRecordStore("Places");
        } catch (RecordStoreException ex) {
            if(debug) System.out.println("Error deleting resources.");
        }
        notifyDestroyed();
    }

    /**
     * Called when MIDlet is started. Checks whether the MIDlet have been
     * already started and initialize/starts or resumes the MIDlet.
     */
    public void startApp() {
        if (midletPaused) {
            resumeMIDlet();
        } else {
            initialize();
            startMIDlet();
        }
        midletPaused = false;
    }

    /**
     * Called when MIDlet is paused.
     */
    public void pauseApp() {
        if(oneSecThread!=null && oneSecThread.isAlive())
        {
            midletPaused = true;
            try {
                oneSecThread.join();
            } catch (InterruptedException ex) {
                oneSecThread.interrupt();
            } finally {
                oneSecThread = null;
            }
        }
    }

    /**
     * Called to signal the MIDlet to terminate.
     *
     * @param unconditional if true, then the MIDlet has to be unconditionally
     * terminated and all resources has to be released.
     */
    public void destroyApp(boolean unconditional) {
        if(oneSecThread!=null)
        {
            if(oneSecThread.isAlive())
            {
                midletPaused = true;
                try {
                    oneSecThread.join();
                } catch (InterruptedException ex) {
                    oneSecThread.interrupt();
                } finally {
                    oneSecThread = null;
                }
            }
            oneSecThread = null;
        }
        sets.setMode(startupMode==MainScreen.LIST?startupMode:screenMode);
        sets.setAnimation(animation);
        sets.setMainScreenMode(mainScreen.getLastImageMode());
        mainScreen.exit();
        if(debug) System.out.println("destroyApp(): mainScreen.MODE= "+screenMode);
        if(debug) System.out.println("destroyApp(): Settings= "+sets.toString());
        try {
            placeDatabase.setSettings(sets); // adding settings before closing database
            Thread.sleep(500); // waiting a little to set the settings
            placeDatabase.closeDatabase();
        } catch (RecordStoreNotOpenException ex) {
            if(debug) System.out.println("RecordStoreNotOpenException"+ex.getMessage());
        } catch (RecordStoreException ex) {
            if(debug) System.out.println("RecordStoreException"+ex.getMessage());
        } catch (InterruptedException ex) {
            if(debug) System.out.println("InterruptedException"+ex.getMessage());
        }
        placeDatabase = null;
    }

    private synchronized void updateMainScreen(PlaceRecord rec)
    {
        if(mainScreen != null)
        {
            if(debug) System.out.println("Main screen is not null");
            if(debug) mainScreen.setError("Main screen is not null");
            if(waitScreen!=null) waitScreen.setText("45%");
            ticker.setString(rec.place_name
                    +commaStr+Planet.getFormattedTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false)+" Hours"
//                    +commaStr+Planet.getDayName(cal.get(Calendar.DAY_OF_WEEK), true)
                    +commaStr+Planet.getFormattedDate(cal.get(Calendar.DATE),cal.get(Calendar.MONTH),cal.get(Calendar.YEAR)));
            mainScreen.setTitle(title);
            if(debug) System.out.println("Day of planet: "+planets[0].getName()+" till next Sunrise");
            if(debug) System.out.println("updateMainScreen Time="+curTime);
            thl = getThisHourLord(); // Experimental. If exception occurs at automatic time update, declare thl here itself and delete global variable
//            thl = getThisHourLord(cal.getTime()); // Experimental. If exception occurs at automatic time update, declare thl here itself and delete global variable
            if(debug) mainScreen.setError("updateMainScreen Time="+curTime);
            nhl = getNextHourLord(thl);
            spl = getSpecialPlanetNearby(false);
//            spl = getSpecialPlanetNearby(cal.getTime(), false);
            if(debug) System.out.println("updateMainScreen: Got hour lords");
            if(debug) mainScreen.setError("updateMainScreen: Got hour lords");
            screenMode = mainScreen.getImageMode();
            if(debug) System.out.println("updateMainScreen: Image mode="+screenMode);
            if(debug) mainScreen.setError("updateMainScreen: Image mode="+screenMode);
            mainScreen.setPlaceName(rec.place_name);
            if(waitScreen!=null) waitScreen.setText("50%");
            if(debug) mainScreen.setError("50%");
            mainScreen.setScreen(mainScreen.createImageWithBackground(mainScreen.getMutableImage(), planets[0], thl, nhl, spl, cal));
            if(debug) mainScreen.setError("70%");
            if(waitScreen!=null) waitScreen.setText("70%");
            mainScreen.setImageMode(screenMode);
        }
    }

    private synchronized void updateSettingsForm(boolean stmode, int wallMode, int listM, boolean fs, boolean ani)
    {
        wallpaperChoices.setSelectedFlags(setWallpaperMode(wallMode, ani));
        listChoices.setSelectedFlags(setListMode(listM));
        startupChoice.setSelectedIndex(0, fs);
        startupChoice.setSelectedIndex(1, stmode);
    }

    public synchronized Planet getThisHourLord()
    {
        long tmp1, tmp2;
//        long nowTime = System.currentTimeMillis();
        long nowTime = curTime;
        if(debug) System.out.println("getThisHourLord: nowTime="+nowTime);
        for(int i=0; i<planets.length; i++)
        {
            tmp1 = planets[i].getStartTime();
            tmp2 = planets[i].getEndTime();
            if(tmp2 > nowTime && nowTime >= tmp1)
            {
                if(debug) System.out.println("getThisHourLord(): "+planets[i].getName()+". Match found!");
                return planets[i];
            }
        }
        return null;
    }

    public synchronized Planet getNextHourLord(Planet curPlanet)
    {
        if(curPlanet == null) return null;
        else if(curPlanet.getName().equals("NA")) return null;
        long tmp1, tmp2;
        long nowTime = curPlanet.getStartTime();
        for(int i=0; i<planets.length; i++)
        {
            tmp1 = planets[i].getStartTime();
            tmp2 = planets[i].getEndTime();
            if(debug) System.out.println("getNextHourLord(): "+tmp1+commaStr+nowTime+commaStr+tmp2);
            if(tmp2 > nowTime && nowTime >= tmp1)
            {
                if(i==23) return nextDay1stPlanet;
                if(debug) System.out.println("getNextHourLord(): "+planets[i+1].getName()+". Match found!");
                return planets[i+1];
            }
        }
        return nextDay1stPlanet;
    }

    public Planet getSpecialPlanetNearby(boolean forThisHourOnly)
    {
        long tmp1, tmp2;
//        long nowTime = System.currentTimeMillis();
        long nowTime = curTime;
        for(int i=0; i<spPlanet.length; i++)
        {
            tmp1 = spPlanet[i].getStartTime();
            tmp2 = spPlanet[i].getEndTime();
            if(tmp2 > nowTime && nowTime >= tmp1)
            {
                if(debug) System.out.println("getSpecialPlanetNearby(): "+spPlanet[i].getName()+". Match found!");
                return spPlanet[i];
            }
        }
        if(debug) System.out.println("getSpecialPlanetNearby: cannot find in 1st loop");
        if(!forThisHourOnly)
        {
            if(debug) System.out.println("getSpecialPlanetNearby: Not this hour only");
            for(int i=0; i<spPlanet.length; i++)
            {
                tmp1 = spPlanet[i].getStartTime();
                if(tmp1 > nowTime)
                {
                    if(debug) System.out.println("getSpecialPlanetNearby(): "+spPlanet[i].getName()+". Match found!");
                    return spPlanet[i];
                }
            }
        }
        if(debug) System.out.println("getSpecialPlanetNearby: cannot find in 2nd loop");
        return nextDay1stSpPlanet;
    }

    public void run()
    {
        if(debug) System.out.println("Run invoked!");
        if(debug) mainScreen.setError("Run invoked!");
        Date updater = new Date();
        curTime = cal.getTime().getTime();
        boolean trigger=false;
        while(oneSecThread!=null && !mainListUpdateSignal && !startFormUpdateSignal && !midletPaused)
        {
            if(mainScreen!=null && mainScreen.isShown())
            {
                if(mainScreen.getExitTrigger()) midletPaused = true; // checks for key '0' being prressed at mainScreen
                else if(mainScreen.getDayAlertTrigger()) displayPlanetAlert(planets[0]); // checks for key '1' being prressed at mainScreen
                else if(mainScreen.getHourAlertTrigger()) displayPlanetAlert(thl); // checks for key '2' being prressed at mainScreen
                else if(mainScreen.getNextAlertTrigger())  // checks for key '3' being prressed at mainScreen
                {
                    if(setWallpaperMode(mainScreen.getImageMode(), animation)[1]) displayPlanetAlert(spl);
                    else  displayPlanetAlert(nhl);
                }
                else if(mainScreen.getHelpAlertTrigger()) displayHelpAlert(); // checks for key '*' being prressed at mainScreen
                else if(mainScreen.getSettingsTrigger()) displaySettingsForm(); // checks for key '#' being prressed at mainScreen
                else if(mainScreen.getPlacesListTrigger()) displayPlacesList(); // checks for key '6' being prressed at mainScreen
                else if(mainScreen.getTimeFormTrigger()) switchDisplayable(null, getTimeForm()); // checks for key '4' being prressed at mainScreen
                animation=mainScreen.ANIMATED;
            }
            if(oneSecThread==null || mainListUpdateSignal || startFormUpdateSignal || midletPaused) break;
            long diff = System.currentTimeMillis()-sysTime;
            sysTime = System.currentTimeMillis();
            curTime += diff;
            cal.set(Calendar.SECOND, cal.get(Calendar.SECOND)+1);
            if(debug) System.out.println("Planet time: "+nhl.getStartTime()+", Current Time: "+curTime);
            if(debug) mainScreen.setError("Planet time: "+nhl.getStartTime()+", Current Time: "+curTime);

            screenMode = mainScreen!=null ? mainScreen.getImageMode() : 0;
            if(screenMode == MainScreen.LIST && planetsList != null && mainScreen.isShown()) // checks if mode is List, specially at startup
            {
                switchDisplayable(null, planetsList);
            }
            
            if(planetsList!=null && planetsList.isShown()) // animate title in case of planets list
            {
                if(cal.get(Calendar.SECOND)%4==0) trigger = !trigger;
                if(trigger) planetsList.setTitle("Day of "+planets[0].getName());
                else planetsList.setTitle(title);
            }

            if(oneSecThread==null || mainListUpdateSignal || startFormUpdateSignal || midletPaused) break;
            if(mainScreenWidth != mainScreen.getWidth() // checks if screen width changed
                    || mainScreenHeight != mainScreen.getHeight() // checks if screen height changed
                    && screenMode != MainScreen.LIST && mainScreen.isShown()) // and if list not shown + screen shown
            {
                if(debug) System.out.println("Screen size changed!");
                if(debug) mainScreen.setError("Screen size changed!");
                mainScreenWidth = mainScreen.getWidth();
                mainScreenHeight = mainScreen.getHeight();
                if(!startFormUpdateSignal) updateMainScreen(placeDatabase.getDefaultRecord());
            }
            if(cal.get(Calendar.SECOND)%60==0) // checks if minute changed
            {
                updater.setTime(curTime);
                cal.setTime(updater);
                ticker.setString(placeDatabase.getDefaultRecord().place_name
                        +commaStr+Planet.getFormattedTime(curTime, cal.getTimeZone(), false)+" Hours"
                        +commaStr+Planet.getFormattedDate(cal.get(Calendar.DATE),cal.get(Calendar.MONTH),cal.get(Calendar.YEAR)));
                if(!startFormUpdateSignal && screenMode != MainScreen.LIST && mainScreen.isShown()) // and if list not shown + screen shown
                    mainScreen.updateScreenTexts(curTime);
                System.gc();
            }

            if(oneSecThread==null || mainListUpdateSignal || startFormUpdateSignal || midletPaused) break;
            if((curTime > thl.getEndTime() || curTime > spl.getEndTime() || mainScreen.getSplPlanetTextChangeTrigger()) && (mainScreen.isShown() || planetsList.isShown()))// checks if next planet start time exceeds current time
            {
                if(debug) System.out.println("Update triggered!");
                if(debug) mainScreen.setError("Update triggered!");
                if(curTime > planets[planets.length-1].getEndTime()) recordStoreModified=true; // triggers fillPlanetsArray in case of day change
                thl=null;
                nhl=null;
                spl=null;
                mainListUpdateSignal = true;
                startFormUpdateSignal = true;
                switchDisplayable(null, getWaitScreen());
            }

            if(oneSecThread==null || mainListUpdateSignal || startFormUpdateSignal || midletPaused) break;
            mainScreen.paintStill();

            if(oneSecThread==null || mainListUpdateSignal || startFormUpdateSignal || midletPaused) break;
            try
            {
                oneSecThread.sleep(1000);
            }
            catch (InterruptedException ex)
            {
                if(oneSecThread!=null) oneSecThread.interrupt();
            }
        }
        updater = null;
        if(debug) System.out.println("Run finished");
        if(debug) mainScreen.setError("Run finished");
        if(midletPaused && mainScreen.getExitTrigger()) switchDisplayable(null, getWaitScreen());
    }

    public void recordAdded(RecordStore recordStore, int recordId) {
        recordStoreModified=true;
    }

    public void recordChanged(RecordStore recordStore, int recordId) {
        recordStoreModified=true;
    }

    public void recordDeleted(RecordStore recordStore, int recordId) {
        recordStoreModified=true;
    }

    public void setWaitScreenText(String text) {
        if (waitScreen != null) {
            waitScreen.setText(text);
        }
    }

    public void itemStateChanged(Item item) {
        if(item instanceof TextField) {
            if(((TextField)item).equals(getTextField6())) {
                    findStr = getTextField6().getString();
                    choiceGroup2.deleteAll();
                    if(findStr.length()>2) {
                    String newCities[] = StringResources.getCityNames(findStr);
                    for(int i=0; i<newCities.length; i++)
                        choiceGroup2.append(newCities[i], null);
                    newCities = null;
                } else {
                    choiceGroup2.append("Atleast 3 characters required", null);
                }
            }
        }
    }

    class UIUpdater implements Executable
    {
        boolean startFormSignal;
        boolean mainListSignal;

        UIUpdater(boolean startFormUpd, boolean mainListUpd)
        {
            mainListSignal = mainListUpd;
            startFormSignal = startFormUpd;
        }

        public void execute() throws Exception
        {
            if(oneSecThread!=null && oneSecThread.isAlive())
            {
                midletPaused = true;
                try {
                    oneSecThread.join();
                } catch (InterruptedException ex) {
                    oneSecThread.interrupt();
                } finally {
                    oneSecThread = null;
                    if(!mainScreen.getExitTrigger()) midletPaused = false;
                }
            }
            if(debug)
            {
                Thread debugthread = new Thread()
                {
                    public void run()
                    {
                        while(mainListUpdateSignal || startFormUpdateSignal)
                        {
                            if(waitScreen.isShown()) waitScreen.setText(mainScreen.getError());
                        }
                    }
                };
                debugthread.start();
            }
            PlaceRecord plr = placeDatabase.getDefaultRecord();
            if(recordStoreModified)
            {
                fillPlanetsArray(plr, cal.getTime());
                recordStoreModified=false;
            }
            if(startFormSignal)
            {
                if(debug) System.out.println("Start form update triggered");
                updateMainScreen(plr);
            }
            if(mainListSignal)
            {
                if(debug) System.out.println("Main list update triggered");
                boolean btmp[] = setListMode(listMode);
                updateMainList(plr, btmp[0], btmp[1], btmp[2], btmp[3]);
            }
            if(mainScreen.getExitTrigger() && midletPaused)
            {
                exitMIDlet();
            }
        }
    }
}
