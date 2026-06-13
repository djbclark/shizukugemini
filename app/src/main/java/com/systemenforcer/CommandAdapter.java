package com.systemenforcer;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class CommandAdapter extends RecyclerView.Adapter<CommandAdapter.CommandViewHolder> {

    private List<CommandDictionary> commands = new ArrayList<>();
    private final OnCommandUpdateListener updateListener;

    public interface OnCommandUpdateListener {
        void onCommandUpdated(CommandDictionary command);
    }

    public CommandAdapter(OnCommandUpdateListener updateListener) {
        this.updateListener = updateListener;
    }

    public void setCommands(List<CommandDictionary> commands) {
        this.commands = commands;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CommandViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_command, parent, false);
        return new CommandViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CommandViewHolder holder, int position) {
        CommandDictionary cmd = commands.get(position);
        holder.bind(cmd);
    }

    @Override
    public int getItemCount() {
        return commands.size();
    }

    class CommandViewHolder extends RecyclerView.ViewHolder {
        TextView txtId, txtDesc, txtSyntax;
        TextInputEditText editUserValue;
        MaterialSwitch switchLocked;
        
        boolean isBinding = false;

        public CommandViewHolder(@NonNull View itemView) {
            super(itemView);
            txtId = itemView.findViewById(R.id.txtId);
            txtDesc = itemView.findViewById(R.id.txtDesc);
            txtSyntax = itemView.findViewById(R.id.txtSyntax);
            editUserValue = itemView.findViewById(R.id.editUserValue);
            switchLocked = itemView.findViewById(R.id.switchLocked);

            switchLocked.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isBinding) return;
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    CommandDictionary cmd = commands.get(pos);
                    cmd.is_locked = isChecked ? 1 : 0;
                    if (editUserValue.getText() != null) {
                        cmd.saved_user_value = editUserValue.getText().toString();
                    }
                    updateListener.onCommandUpdated(cmd);
                }
            });

            editUserValue.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override
                public void afterTextChanged(Editable s) {
                    if (isBinding) return;
                    int pos = getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        CommandDictionary cmd = commands.get(pos);
                        cmd.saved_user_value = s.toString();
                    }
                }
            });
            
            editUserValue.setOnFocusChangeListener((v, hasFocus) -> {
                if (!hasFocus && !isBinding) {
                    int pos = getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        updateListener.onCommandUpdated(commands.get(pos));
                    }
                }
            });
        }

        public void bind(CommandDictionary cmd) {
            isBinding = true;
            txtId.setText(cmd.id + " [" + cmd.subsystem_type + "]");
            txtDesc.setText(cmd.description);
            txtSyntax.setText(cmd.parameter_syntax);
            editUserValue.setText(cmd.saved_user_value != null ? cmd.saved_user_value : "");
            switchLocked.setChecked(cmd.is_locked == 1);
            isBinding = false;
        }
    }
}
