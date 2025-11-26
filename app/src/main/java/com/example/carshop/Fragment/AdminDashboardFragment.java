package com.example.carshop.Fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carshop.Adapter.RecentListingsAdapter;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.OrderStatus;
import com.example.carshop.R;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class AdminDashboardFragment extends Fragment {

    private DatabaseReference carsRef, ordersRef, usersRef;
    private ValueEventListener totalCarsListener, ordersListener, newListingsListener, userActivityListener, recentListingsListener;
    private Query newListingsQuery, userActivityQuery, recentListingsQuery;
    private final NumberFormat integerFormatter = NumberFormat.getIntegerInstance(Locale.US);

    private TextView totalCarsValue, newListingsValue, pendingOrdersValue, recentActivityValue, recentListingsEmptyView;
    private RecyclerView recentListingsRecycler;
    private RecentListingsAdapter recentListingsAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_admin_dashboard, container, false);
        initViews(view);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        FirebaseDatabase database = FirebaseDatabase.getInstance();
        carsRef = database.getReference("Cars");
        ordersRef = database.getReference("orders");
        usersRef = database.getReference("users");

        setupRecentListingsSection();
        loadStatistics();
        loadRecentListings();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        removeListener(carsRef, totalCarsListener);
        removeListener(newListingsQuery, newListingsListener);
        removeListener(ordersRef, ordersListener);
        removeListener(userActivityQuery, userActivityListener);
        removeListener(recentListingsQuery, recentListingsListener);
    }

    private void initViews(View view) {
        totalCarsValue = view.findViewById(R.id.totalCarsValue);
        newListingsValue = view.findViewById(R.id.newListingsValue);
        pendingOrdersValue = view.findViewById(R.id.pendingOrdersValue);
        recentActivityValue = view.findViewById(R.id.recentActivityValue);
        recentListingsRecycler = view.findViewById(R.id.recentListingsRecycler);
        recentListingsEmptyView = view.findViewById(R.id.recentListingsEmptyView);
    }

    private void setupRecentListingsSection() {
        recentListingsRecycler.setLayoutManager(new LinearLayoutManager(getContext()));
        recentListingsAdapter = new RecentListingsAdapter();
        recentListingsRecycler.setAdapter(recentListingsAdapter);
    }

    private void loadStatistics() {
        totalCarsListener = createStatListener(totalCarsValue);
        carsRef.addValueEventListener(totalCarsListener);

        long sevenDaysAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000L);
        newListingsQuery = carsRef.orderByChild("createdAt").startAt(sevenDaysAgo);
        newListingsListener = createStatListener(newListingsValue);
        newListingsQuery.addValueEventListener(newListingsListener);

        ordersListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                long undelivered = 0;
                for (DataSnapshot child : snapshot.getChildren()) {
                    String status = child.child("status").getValue(String.class);
                    if (!OrderStatus.isDelivered(status) && !OrderStatus.CANCELLED.equalsIgnoreCase(status)) {
                        undelivered++;
                    }
                }
                updateStat(pendingOrdersValue, undelivered);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
        ordersRef.addValueEventListener(ordersListener);

        userActivityQuery = usersRef.orderByChild("lastLoginAt").startAt(sevenDaysAgo);
        userActivityListener = createStatListener(recentActivityValue);
        userActivityQuery.addValueEventListener(userActivityListener);
    }

    private ValueEventListener createStatListener(TextView textView) {
        return new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                updateStat(textView, snapshot.getChildrenCount());
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        };
    }

    private void loadRecentListings() {
        recentListingsQuery = carsRef.orderByChild("createdAt").limitToLast(5);
        recentListingsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<CarDomain> recent = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    CarDomain car = child.getValue(CarDomain.class);
                    if (car != null) {
                        car.setId(child.getKey());
                        recent.add(car);
                    }
                }
                Collections.sort(recent, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                recentListingsAdapter.setItems(recent);
                recentListingsEmptyView.setVisibility(recent.isEmpty() ? View.VISIBLE : View.GONE);
                if (recent.isEmpty()) {
                    recentListingsEmptyView.setText("No recent listings yet.");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                recentListingsEmptyView.setVisibility(View.VISIBLE);
                recentListingsEmptyView.setText("Failed to load listings.");
            }
        };
        recentListingsQuery.addValueEventListener(recentListingsListener);
    }

    private void updateStat(TextView view, long value) {
        if (view != null) {
            view.setText(integerFormatter.format(value));
        }
    }

    private void removeListener(DatabaseReference ref, ValueEventListener listener) {
        if (ref != null && listener != null) ref.removeEventListener(listener);
    }

    private void removeListener(Query query, ValueEventListener listener) {
        if (query != null && listener != null) query.removeEventListener(listener);
    }
}