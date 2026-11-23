/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */

package com.sounaks.mobile.planethour;

import java.util.Vector;
import javax.microedition.rms.*;

/**
 *
 * @author Sounak Choudhury
 */
public class Database
{
    protected volatile RecordStore thisPhoneStore;
    protected PlaceRecord defaultPlaceRecord = null;
    protected Settings settings = null;
    protected Vector places;
    private boolean debug = false;
//    private String record,temprec;
    private int tempid;
//    private RecordEnumeration renum;
    private final char semiColon=';';
    
    Database()
    {
        places=new Vector();
    }
    
    /**
     * Initializes the database and if it's not a new database, loads the recordID of the last record out of the first position in the <code>RecordStore</code>.
     * We have stored it there when we closed the database, then checks each ID from 1 to lastID to see if they exist in the database and then add the IDs that exist to the recordIDs <code>Vector</code>
     * @param storeName The name of the <code>RecordStore</code> to open
     * @throws <code>RecordStoreNotFoundException</code> is thrown if the <code>RecordStore</code> indicated with <code>fileName</code> cannot be found
     * @throws <code>RecordStoreException</code> is thrown when a general exception occurs in a <code>RecordStore</code> operation
     * @throws <code>RecordStoreFullException</code> is thrown when the storage system is is full
     */
    public boolean loadDatabase(String storeName) throws RecordStoreNotFoundException, RecordStoreException, RecordStoreFullException
    {
        places.removeAllElements();
        thisPhoneStore = RecordStore.openRecordStore(storeName, true);
        places=getAvailablePlaces(); // actual loading of database
        if(debug) System.out.println("Places size at init:"+places.size());
        String record;
        boolean fb;
        if(!places.isEmpty()) // implies there are more than 1 record in the store
        {
            fb = false;
            try
            {
                boolean found=false;
                for (int i = 0; i < places.size(); i++)
                {
                    if(((PlaceRecord)places.elementAt(i)).place_name.equals(defaultPlaceRecord.place_name)) // checking for the pressence of last time selected ID
                    {
                        found=true;
                        break;
                    }
                }
                if(!found) // if defaultPlaceRecord is not found in places then assign 1st item of places to it
                {
                    defaultPlaceRecord=(PlaceRecord)places.elementAt(0);
                    record = textForm(defaultPlaceRecord, settings);
                    thisPhoneStore.setRecord(1, record.getBytes(), 0, record.getBytes().length);
                }
            }
            catch (InvalidRecordIDException iri)
            {
                if(debug) System.out.println("Invalid record ID!");
                throw new RecordStoreException(iri.getMessage());
            }
        }
        else
        {
            // this may be the 1st run
            fb = true;
            addPlace(PlaceRecord.capital());
            setSettings(Settings.defaultSettings());
            places=getAvailablePlaces();
        }
        record=null;
        return fb;
    }
    
    /**
     * Close the database and remove it from mobile storage if it is empty
     * @throws <code>RecordStoreNotOpenException</code> is thrown when trying to close a <code>RecordStore</code> that is not open
     * @throws <code>RecordStoreException</code> is thrown when a general exception occurs in a <code>RecordStore</code> operation
     */
    public void closeDatabase() throws RecordStoreNotOpenException, RecordStoreException
    {
        if (thisPhoneStore.getNumRecords() == 0)
        {
            String fileName = thisPhoneStore.getName();
            thisPhoneStore.closeRecordStore();
            RecordStore.deleteRecordStore(fileName);
        }
        else
        {
            thisPhoneStore.closeRecordStore();
        }
        places = null;
    }

    /**
     * Remove the database from mobile storage
     * @param fileName the name of the <code>RecordStore</code> to remove
     */
    public void deleteDatabase(String fileName) throws RecordStoreNotFoundException, RecordStoreException
    {
        RecordStore.deleteRecordStore(fileName);
        loadDatabase(fileName);
    }
    
    public void addRecordListener(RecordListener listener)
    {
        thisPhoneStore.addRecordListener(listener);
    }
    
    public void removeRecordListener(RecordListener listener)
    {
        thisPhoneStore.removeRecordListener(listener);
    }
    
    /**
     * Add the place to the database and sets it as default place record.
     * Update the database's defaultPlaceRecord i.e. 1st record, if and only if the record to be added is the 1st record.
     * @param record The record data to be added to the database
     * @throws <code>RecordStoreNotOpenException</code> is thrown when trying to close a <code>RecordStore</code> that is not open
     * @throws <code>RecordStoreFullException</code> is thrown when the storage system is is full
     * @throws <code>RecordStoreException</code> is thrown when a general exception occurs in a <code>RecordStore</code> operation
     */
    public synchronized boolean addPlace(PlaceRecord placeName) throws RecordStoreNotOpenException, RecordStoreFullException, RecordStoreException
    {
        boolean added = false;
        if(exists(placeName.place_name)) 
            throw new RecordStoreException("Place "+placeName.place_name+" already exists. Please enter a different place. To edit that place, select it and use edit option."); // if the list already contains the record to be added.
        String record=textForm(placeName);
        if (thisPhoneStore.getNumRecords() != 0) // if the list is not empty, adding and setting it default.
        {
            thisPhoneStore.addRecord(record.getBytes(), 0, record.getBytes().length);
            places.addElement(placeName);
            return true;
        }
        else // adding 2 times so that the 1st record be default record. If it fails then setting this record as id 1.
        {
            thisPhoneStore.addRecord(record.getBytes(), 0, record.getBytes().length);
            places.addElement(placeName);
            try
            {
                thisPhoneStore.addRecord(record.getBytes(), 0, record.getBytes().length);
                added = true;
            }
            catch(RecordStoreException rs)
            {
                thisPhoneStore.setRecord(1, record.getBytes(), 0, record.getBytes().length);
                throw rs;
            }
            defaultPlaceRecord = placeName;
        }
        record=null;
        return added;
    }

    /**
     * Remove the place from the database.
     * Update the database's defaultPlaceRecord i.e. 1st record, if and only if the record to be deleted matches the 1st record.
     * @param record The record data to be added to the database
     * @throws <code>RecordStoreNotOpenException</code> is thrown when trying to close a <code>RecordStore</code> that is not open
     * @throws <code>RecordStoreFullException</code> is thrown when the storage system is is full
     * @throws <code>RecordStoreException</code> is thrown when a general exception occurs in a <code>RecordStore</code> operation
     */
    public synchronized boolean removePlace(PlaceRecord placeToDelete) throws RecordStoreNotOpenException, RecordStoreFullException, RecordStoreException
    {
        boolean removed=false;
        String record, temprec;
        int j=0, id=-1;
        if(places.isEmpty())
            throw new RecordStoreException("Nothing to be removed.");
        else if(places.size()==1)
            throw new RecordStoreException("Last record cannot be removed.");

        RecordEnumeration renum = thisPhoneStore.enumerateRecords(null, null, true);
        while(renum.hasNextElement())
        {
            tempid = renum.nextRecordId();
            temprec = new String(thisPhoneStore.getRecord(tempid));
            if(temprec.startsWith(placeToDelete.place_name) && tempid!=1) // search and delete from record store except record id-1
            {
                thisPhoneStore.deleteRecord(tempid);
                if(debug) System.out.println("Store delete: "+placeToDelete.place_name+", RecID: "+tempid);
                j+=1;
                break;
            }
        }
        renum.destroy();
        renum=null;
        temprec=null;
        if(j>=1) // remove from vector only if removed from record store
        {
            id = places.indexOf(placeToDelete);
            places.removeElementAt(id);
            if(debug) System.out.println("Vector delete: "+placeToDelete.place_name);
            j+=1;
        }
        if(placeToDelete.place_name.equals(defaultPlaceRecord.place_name)) // search and delete if default record and reset default
        {
            int nextIndex=0; // here places.size is after removing record element
            if(id < places.size() && id>=0) nextIndex=id; // checking if id (an element number) exists within places
            else if((id-1)<places.size() && (id-1)>=0) nextIndex=id-1; // ----- do -----
            else if((id+1)<places.size() && (id+1)>=0) nextIndex=id+1; // ----- do -----
            defaultPlaceRecord=(PlaceRecord)places.elementAt(nextIndex);
            if(debug) System.out.println("Next index: "+defaultPlaceRecord.place_name);
            record = textForm(defaultPlaceRecord, settings);
            thisPhoneStore.setRecord(1, record.getBytes(), 0, record.getBytes().length);
        }

        if(j==2) removed = true;
        record=null;
        return removed;
    }

    /**
     * Update the existing place in the database.
     * Update the database's defaultPlaceRecord i.e. 1st record, if and only if the record to be updated is the 1st record.
     * @param record The record data to be added to the database
     * @throws <code>RecordStoreNotOpenException</code> is thrown when trying to close a <code>RecordStore</code> that is not open
     * @throws <code>RecordStoreFullException</code> is thrown when the storage system is is full
     * @throws <code>RecordStoreException</code> is thrown when a general exception occurs in a <code>RecordStore</code> operation
     */
    public synchronized boolean updatePlace(PlaceRecord placeToUpdate) throws RecordStoreNotOpenException, RecordStoreFullException, RecordStoreException
    {
        boolean updated=false;
        String record, temprec;
        int j=0;
        if(places.isEmpty())
        {
            throw new RecordStoreException("Cannot update in empty record store.");
        }
        record=textForm(placeToUpdate);

        RecordEnumeration renum = thisPhoneStore.enumerateRecords(null, null, true);
        while(renum.hasNextElement())
        {
            tempid = renum.nextRecordId();
            temprec = new String(thisPhoneStore.getRecord(tempid));
            if(temprec.startsWith(placeToUpdate.place_name)) // search and delete from record store
            {
                thisPhoneStore.setRecord(tempid, record.getBytes(), 0, record.getBytes().length);
                j+=1;
                break;
            }
        }
        renum.destroy();
        renum=null;
        temprec=null;
        if(j==1) // update in vector only if updated in record store
        {
            int id = places.indexOf(placeToUpdate);
            places.setElementAt(placeToUpdate, id);
            j+=1;
        }
        if(placeToUpdate.place_name.equals(defaultPlaceRecord.place_name) && !places.isEmpty()) // search and delete if default record and reset default
        {
            defaultPlaceRecord=placeToUpdate;
            record = textForm(defaultPlaceRecord, settings);
            thisPhoneStore.setRecord(1, record.getBytes(), 0, record.getBytes().length);
        }
        record=null;
        if(j==2) updated=true;
        return updated;
    }

    public synchronized boolean setSettings(Settings defaultSettings) throws RecordStoreNotOpenException, RecordStoreFullException, RecordStoreException
    {
        if(places.isEmpty())
        {
            throw new RecordStoreException("Cannot update in empty record store.");
        }
        String record=textForm(defaultPlaceRecord, defaultSettings);
        thisPhoneStore.setRecord(1, record.getBytes(), 0, record.getBytes().length);
        record=null;
        return true;
    }
    
    public Settings getDefaultSettings()
    {
        return settings;
    }

    /**
     * Gets the default / previously selected record from the database.
     * @return <code>PlaceRecord</code> having the default selected place
     */
    public PlaceRecord getDefaultRecord()
    {
        return defaultPlaceRecord;
    }

    /**
     * Gets the default / previously selected record from the database.
     * @return An integer having default selected place index.
     */
    public int getDefaultRecordIndex()
    {
        for(int i=0; i<places.size(); i++)
        {
            if(((PlaceRecord)places.elementAt(i)).place_name.equals(defaultPlaceRecord.place_name)) return i;
        }
        return -1;
    }

    /**
     * Sets the default / selected record in the database.
     * @return Return true if successful
     */
    public boolean setDefaultRecord(PlaceRecord rec)
    {
        if(exists(rec.place_name)) // if rec is found in places then assign it to defaultPlaceRecord
        {
            try
            {
                defaultPlaceRecord=rec;
                String record = textForm(defaultPlaceRecord, settings);
                thisPhoneStore.setRecord(1, record.getBytes(), 0, record.getBytes().length);
                record=null;
                return true;
            } 
            catch (RecordStoreException ex) 
            {
                if(debug) System.out.println("Error occurred while setting default record. "+ex.getMessage());
                return false;
            }
        }
        else
        {
            if(debug) System.out.println("Given record does not exist to be set as default.");            
            return false;
        }
    }

    /**
     * Sets the default / selected record in the database. Where index is between 0 and number of records-1.
     * @param index An integer having the index to select
     * @return true if successful.
     */
    public boolean setDefaultRecordIndex(int index) throws ArrayIndexOutOfBoundsException
    {
        PlaceRecord tmp = defaultPlaceRecord;
        String record;
        boolean setDone = false;
        try 
        {
            defaultPlaceRecord = (PlaceRecord)places.elementAt(index);
            record = textForm(defaultPlaceRecord, settings);
            thisPhoneStore.setRecord(1, record.getBytes(), 0, record.getBytes().length);
            setDone = true;
        } 
        catch (ArrayIndexOutOfBoundsException ae)
        {
            throw ae;
        }
        catch (RecordStoreException ex) 
        {
            setDone = false;
        }
        finally
        {
            record=null;            
        }
            if(!setDone)
            {
                defaultPlaceRecord = tmp;
                return false;
            }
            else
                return true;
    }

    /**
     * Searches the database and returns the <code>PlaceRecord</code> corresponding to the place_name <code>String</code> given.
     * @param place_name The place name to be searched for in the database.
     * @return Returns <code>PlaceRecord</code> having the given place_name.
     */
    public PlaceRecord getRecord(String place_name)
    {
        for(int i=0; i<places.size(); i++)
        {
            if(((PlaceRecord)places.elementAt(i)).place_name.equals(place_name)) return (PlaceRecord)places.elementAt(i);
        }
        return null;
    }
    
     /**
      * Searches the database for the existence of the given place name.
      * @param placeName The <code>String</code> place name to be searched.
      * @return true if the given place name is found within this database.
      */
    public boolean exists(String placeName)
    {
        if(getRecord(placeName)==null) return false;
        else return true;
    }

    /**
     * Searches the database and returns the <code>PlaceRecord</code> corresponding to the place_name <code>String</code> given.
     * @param index The place name to be searched for in the database.
     * @return Returns <code>PlaceRecord</code> having the given place_name.
     */
    public PlaceRecord getRecord(int index)
    {
        return (PlaceRecord)places.elementAt(index);
    }

    /**
     * Searches the database and returns the index of the <code>PlaceRecord</code> corresponding to the place_name <code>String</code> given.
     * @param place_name The place name to be searched for in the database.
     * @return Returns an integer which is the index of the given place_name in the database.
     */
    public int getRecordIndex(String place_name)
    {
        for(int i=0; i<places.size(); i++)
        {
            if(((PlaceRecord)places.elementAt(i)).place_name.equals(place_name)) return i;
        }
        return -1;
    }

    /**
     * Private method used internally by other methods to save a <code>String</code> to the database.
     * This method takes a <code>PlaceRecord</code> as input and returns a ';' delimited <code>String</code> having all place record properties/fields.
     * @param record The <code>PlaceRecord</code> from which the <code>String</code> is to be constructed.
     * @return A <code>String</code> which can be saved in the database.
     */
    private String textForm(PlaceRecord record)
    {        
        return record.place_name+semiColon+record.latitude+semiColon+record.north_south+semiColon+record.longitude+semiColon+record.east_west+semiColon+record.time_zone;
    }
    
    /**
     * Private method used internally by other methods to save a <code>String</code> to the database.
     * This method takes a <code>PlaceRecord</code> as input and returns a ';' delimited <code>String</code> having all place record properties/fields.
     * @param record The <code>PlaceRecord</code> from which the <code>String</code> is to be constructed.
     * @return A <code>String</code> which can be saved in the database.
     */
    private String textForm(PlaceRecord record, Settings set)
    {        
        return record.place_name+semiColon+record.latitude+semiColon+record.north_south+semiColon+record.longitude+semiColon+record.east_west+semiColon+record.time_zone+semiColon+set.toString();
    }
    
    /**
     * Gets a <code>Vector</code> containing all the saved <code>PlaceRecord</code>'s in the database.
     * @return Returns a <code>Vector</code> containing all the saved <code>PlaceRecord</code>'s in the database.
     * @throws <code>RecordStoreNotOpenException</code> is thrown when trying to close a <code>RecordStore</code> that is not open
     * @throws <code>RecordStoreFullException</code> is thrown when the storage system is is full
     * @throws <code>RecordStoreException</code> is thrown when a general exception occurs in a <code>RecordStore</code> operation
     */
    public Vector getAvailablePlaces() throws RecordStoreNotOpenException, RecordStoreException, RecordStoreFullException
    {
        Vector names;
        String temprec;
        try
        {
            RecordEnumeration renum = thisPhoneStore.enumerateRecords(null, null, true);
            names=new Vector(renum.numRecords());
            if(debug) System.out.println("renum.numRecords="+renum.numRecords());
            while(renum.hasNextElement())
            {
                tempid = renum.nextRecordId();
                temprec = new String(thisPhoneStore.getRecord(tempid));
                if(tempid!=1)
                {
                    if(debug) System.out.println("Record "+tempid+": "+temprec);
                    names.addElement(new PlaceRecord(temprec));
                }
                else
                {
                    defaultPlaceRecord = new PlaceRecord(temprec);
                    settings = new Settings(temprec);
                }
            }
            renum.destroy();
            renum=null;
            temprec=null;
        }
        catch (RecordStoreNotOpenException rsno)
        {
            throw new RecordStoreException(rsno.getMessage());
        }
        return names;
    }
    
    /**
     * Return the number of places in the database
     * @return the number of places in the database
     */
    public int getPlacesCount()
    {
        return places.size();
    }
    
    /**
     * Return the number of records in the database
     * @return the number of records in the database
     * @throws <code>RecordStoreNotOpenException</code> is thrown when trying to close a <code>RecordStore</code> that is not open
     */
    public int getNumRecords() throws RecordStoreNotOpenException
    {
        return thisPhoneStore.getNumRecords();
    }
}
