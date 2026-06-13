package com.systemenforcer;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "command_dictionary")
public class CommandDictionary {
    @PrimaryKey
    @NonNull
    public String id;               // e.g., "pm", "dpm", "display"
    public String subsystem_type;   // "FRAMEWORK_CMD" or "SYSTEM_BIN"
    public String description;
    public String parameter_syntax; // e.g., "pm disable <PACKAGE>"
    public String saved_user_value; // operator-supplied arguments
    public int is_locked;           // 1 = active enforcement, 0 = idle

    public CommandDictionary(@NonNull String id, String subsystem_type,
                             String description, String parameter_syntax,
                             String saved_user_value, int is_locked) {
        this.id = id;
        this.subsystem_type = subsystem_type;
        this.description = description;
        this.parameter_syntax = parameter_syntax;
        this.saved_user_value = saved_user_value;
        this.is_locked = is_locked;
    }
}
