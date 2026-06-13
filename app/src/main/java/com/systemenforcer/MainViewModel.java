package com.systemenforcer;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainViewModel extends AndroidViewModel {
    private final CommandDao commandDao;
    private final MutableLiveData<List<CommandDictionary>> commands = new MutableLiveData<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public MainViewModel(@NonNull Application application) {
        super(application);
        commandDao = AppDatabase.getDatabase(application).commandDao();
        loadCommands();
    }

    public LiveData<List<CommandDictionary>> getCommands() {
        return commands;
    }

    public void loadCommands() {
        executor.execute(() -> {
            commands.postValue(commandDao.getAllCommands());
        });
    }

    public void updateCommand(CommandDictionary command) {
        executor.execute(() -> {
            commandDao.updateCommand(command);
            loadCommands(); // reload after update
        });
    }
    
    public void runScanners() {
        executor.execute(() -> {
            Scanners.runScanners(commandDao);
            loadCommands();
        });
    }
}
