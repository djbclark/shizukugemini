package com.systemenforcer;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface CommandDao {
    @Query("SELECT * FROM command_dictionary")
    List<CommandDictionary> getAllCommands();

    @Query("SELECT * FROM command_dictionary WHERE is_locked = 1")
    List<CommandDictionary> getLockedCommands();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertCommand(CommandDictionary command);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertCommands(List<CommandDictionary> commands);

    @Update
    void updateCommand(CommandDictionary command);
    
    @Query("DELETE FROM command_dictionary")
    void deleteAll();
}
