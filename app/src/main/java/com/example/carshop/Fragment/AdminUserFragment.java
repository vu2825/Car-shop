package com.example.carshop.Fragment;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carshop.Adapter.AdminUserAdapter;
import com.example.carshop.Models.User;
import com.example.carshop.R;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class AdminUserFragment extends Fragment implements AdminUserAdapter.OnUserClickListener {

    private static final String TAG = "AdminUserFragment";
    private RecyclerView usersRecycler;
    private AdminUserAdapter adapter;
    private ArrayList<User> userList;
    private ArrayList<User> filteredList;
    private DatabaseReference usersRef;
    private ValueEventListener usersListener;
    private EditText searchUsers;
    private FloatingActionButton addUserBtn;
    private FirebaseAuth mAuth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_users, container, false);

        mAuth = FirebaseAuth.getInstance();

        usersRecycler = view.findViewById(R.id.usersRecycler);
        usersRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        searchUsers = view.findViewById(R.id.searchUsers);
        addUserBtn = view.findViewById(R.id.addUserBtn);

        userList = new ArrayList<>();
        filteredList = new ArrayList<>();
        adapter = new AdminUserAdapter(requireContext(), filteredList, this);
        usersRecycler.setAdapter(adapter);

        usersRef = FirebaseDatabase.getInstance().getReference("users");
        loadUsers();
        setupSearch();
        setupAddUserButton();

        return view;
    }

    private void loadUsers() {
        usersListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userList.clear();
                for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                    User user = userSnapshot.getValue(User.class);
                    if (user != null) {
                        userList.add(user);
                    }
                }
                filterUsers(searchUsers.getText().toString());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Failed to load users.", error.toException());
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Failed to load users.", Toast.LENGTH_SHORT).show();
                }
            }
        };
        usersRef.addValueEventListener(usersListener);
    }

    private void setupSearch() {
        searchUsers.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterUsers(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupAddUserButton() {
        addUserBtn.setOnClickListener(v -> showAddUserDialog());
    }

    private void showAddUserDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_add_user, null);
        builder.setView(dialogView);

        final EditText editUserName = dialogView.findViewById(R.id.editUserName);
        final EditText editUserEmail = dialogView.findViewById(R.id.editUserEmail);
        final EditText editUserPassword = dialogView.findViewById(R.id.editUserPassword);

        builder.setPositiveButton("Add", (dialog, which) -> {
            String name = editUserName.getText().toString().trim();
            String email = editUserEmail.getText().toString().trim();
            String password = editUserPassword.getText().toString().trim();

            if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(getContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }
            
            createUser(name, email, password);
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void createUser(String name, String email, String password) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(requireActivity(), task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser firebaseUser = mAuth.getCurrentUser();
                        if (firebaseUser != null) {
                            String userId = firebaseUser.getUid();
                            User user = new User(name, email, ""); // Empty avatar URL for now

                            usersRef.child(userId).setValue(user).addOnCompleteListener(dbTask -> {
                                if (dbTask.isSuccessful()) {
                                    Toast.makeText(getContext(), "User created successfully.", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(getContext(), "Failed to save user data.", Toast.LENGTH_SHORT).show();
                                }
                            });
                        }
                    } else {
                        Log.w(TAG, "createUserWithEmail:failure", task.getException());
                        Toast.makeText(getContext(), "Authentication failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void filterUsers(String query) {
        filteredList.clear();
        if (query.isEmpty()) {
            filteredList.addAll(userList);
        } else {
            String lowerCaseQuery = query.toLowerCase();
            for (User user : userList) {
                if ((user.getName() != null && user.getName().toLowerCase().contains(lowerCaseQuery)) || 
                    (user.getEmail() != null && user.getEmail().toLowerCase().contains(lowerCaseQuery))) {
                    filteredList.add(user);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    @Override
    public void onUserClick(User user) {
        // TODO: Implement navigation to user details screen
        Toast.makeText(getContext(), "Clicked on " + user.getName(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (usersRef != null && usersListener != null) {
            usersRef.removeEventListener(usersListener);
        }
    }
}