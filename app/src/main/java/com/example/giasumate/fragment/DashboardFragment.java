package com.example.giasumate.fragment;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.giasumate.MainActivity;
import com.example.giasumate.R;
import com.example.giasumate.cloud.SyncManager;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Tutor;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class DashboardFragment extends Fragment {

    private TextView tvHeaderDate;
    private TextView tvWelcomeName;
    private TextView tvHeaderSubtitle;
    private TextView tvStudentCount;
    private TextView tvSessionCount;
    private TextView tvHomeworkCount;
    private TextView tvTuitionTotal;
    private TextView tvUpcomingClass;
    private TextView tvUpcomingTime;
    private TextView tvTaskProgress;
    private TextView tvTodayStatus;
    private Button btnSyncFirebase;
    private Button btnLogout;
    private ImageView imgNotificationBell;

    private DatabaseHelper databaseHelper;
    private FirebaseAuth firebaseAuth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);

        firebaseAuth = FirebaseAuth.getInstance();
        if (getContext() != null) {
            databaseHelper = new DatabaseHelper(getContext());
        }

        tvHeaderDate = view.findViewById(R.id.tvHeaderDate);
        tvWelcomeName = view.findViewById(R.id.tvWelcomeName);
        tvHeaderSubtitle = view.findViewById(R.id.tvHeaderSubtitle);
        tvStudentCount = view.findViewById(R.id.tvStudentCount);
        tvSessionCount = view.findViewById(R.id.tvSessionCount);
        tvHomeworkCount = view.findViewById(R.id.tvHomeworkCount);
        tvTuitionTotal = view.findViewById(R.id.tvTuitionTotal);
        tvUpcomingClass = view.findViewById(R.id.tvUpcomingClass);
        tvUpcomingTime = view.findViewById(R.id.tvUpcomingTime);
        tvTaskProgress = view.findViewById(R.id.tvTaskProgress);
        tvTodayStatus = view.findViewById(R.id.tvTodayStatus);

        btnSyncFirebase = view.findViewById(R.id.btnSyncFirebase);
        btnLogout = view.findViewById(R.id.btnLogout);
        imgNotificationBell = view.findViewById(R.id.imgNotificationBell);

        updateHeaderDate();
        loadDashboardData();

        if (btnSyncFirebase != null) {
            btnSyncFirebase.setOnClickListener(v -> performSafeSync());
        }

        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).logout();
                }
            });
        }

        if (imgNotificationBell != null) {
            imgNotificationBell.setOnClickListener(v -> {
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Không có thông báo mới", Toast.LENGTH_SHORT).show();
                }
            });
        }

        return view;
    }

    private boolean isInternetAvailable() {
        Context context = getContext();
        if (context == null) {
            return false;
        }

        ConnectivityManager manager =
                (ConnectivityManager) context.getSystemService(
                        Context.CONNECTIVITY_SERVICE
                );

        if (manager == null || manager.getActiveNetwork() == null) {
            return false;
        }

        NetworkCapabilities capabilities =
                manager.getNetworkCapabilities(manager.getActiveNetwork());

        return capabilities != null
                && capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_INTERNET
        )
                && capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_VALIDATED
        );
    }

    private void performSafeSync() {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null || databaseHelper == null) {
            if (getContext() != null) {
                Toast.makeText(getContext(), "Chưa đăng nhập tài khoản.", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        Tutor tutor = databaseHelper.getTutorByUid(currentUser.getUid());
        if (tutor == null || !currentUser.getUid().equals(tutor.getFirebase_uid())) {
            if (getContext() != null) {
                Toast.makeText(getContext(), "Xung đột thông tin gia sư trên thiết bị. Đã dừng đồng bộ.", Toast.LENGTH_LONG).show();
            }
            return;
        }

        if (!isInternetAvailable()) {
            if (getContext() != null) {
                Toast.makeText(
                        getContext(),
                        "Không có kết nối Internet. Vui lòng kiểm tra mạng và thử lại.",
                        Toast.LENGTH_LONG
                ).show();
            }
            return;
        }

        if (btnSyncFirebase != null) btnSyncFirebase.setEnabled(false);
        if (getContext() != null) {
            Toast.makeText(getContext(), "Đang kiểm tra dữ liệu và đồng bộ lên Firebase...", Toast.LENGTH_SHORT).show();
        }

        SyncManager syncManager = new SyncManager(databaseHelper);
        syncManager.pushSingleTutorDataSafe(currentUser.getUid(), tutor.getTutor_id(), (success, message) -> {
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (btnSyncFirebase != null) btnSyncFirebase.setEnabled(true);
                    if (getContext() != null) {
                        Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
                    }
                    if (success) {
                        loadDashboardData();
                    }
                });
            }
        });
    }

    private void updateHeaderDate() {
        if (tvHeaderDate != null) {
            try {
                Calendar calendar = Calendar.getInstance();
                SimpleDateFormat sdf = new SimpleDateFormat("EEEE, dd 'THÁNG' MM", new Locale("vi", "VN"));
                String dateStr = sdf.format(calendar.getTime()).toUpperCase();
                tvHeaderDate.setText(dateStr);
            } catch (Exception e) {
                tvHeaderDate.setText("THỨ HAI, 07 THÁNG 12");
            }
        }
    }

    private void loadDashboardData() {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null || databaseHelper == null) {
            return;
        }

        // Lấy thông tin Tutor từ SQLite bằng Firebase UID
        Tutor tutor = databaseHelper.getTutorByUid(currentUser.getUid());
        if (tutor != null && tutor.getFullName() != null && !tutor.getFullName().isEmpty()) {
            if (tvWelcomeName != null) {
                tvWelcomeName.setText("Xin chào, " + tutor.getFullName() + "!");
            }
        } else {
            if (tvWelcomeName != null) {
                tvWelcomeName.setText("Xin chào, Gia sư!");
            }
            return;
        }

        int tutorId = tutor.getTutor_id();

        // Tính ngày và giờ hiện tại
        SimpleDateFormat sdfDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat sdfTime = new SimpleDateFormat("HH:mm", Locale.getDefault());
        Calendar calendar = Calendar.getInstance();
        String todayDate = sdfDate.format(calendar.getTime());
        String currentTime = sdfTime.format(calendar.getTime());

        Calendar calMon = (Calendar) calendar.clone();
        calMon.setFirstDayOfWeek(Calendar.MONDAY);
        calMon.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        String weekStart = sdfDate.format(calMon.getTime());

        Calendar calSun = (Calendar) calendar.clone();
        calSun.setFirstDayOfWeek(Calendar.MONDAY);
        calSun.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY);
        String weekEnd = sdfDate.format(calSun.getTime());

        try {
            // 1. Số học sinh đang học
            int activeStudents = databaseHelper.getActiveStudentCount(tutorId);
            if (tvStudentCount != null) {
                tvStudentCount.setText(String.valueOf(activeStudents));
            }

            // 2. Số buổi dạy trong tuần hiện tại
            int sessionsThisWeek = databaseHelper.getSessionsInWeekCount(tutorId, weekStart, weekEnd);
            if (tvSessionCount != null) {
                tvSessionCount.setText(String.valueOf(sessionsThisWeek));
            }

            // 3. Số bài tập chờ chấm
            int homeworkToGrade = databaseHelper.getHomeworkToGradeCount(tutorId);
            if (tvHomeworkCount != null) {
                tvHomeworkCount.setText(String.valueOf(homeworkToGrade));
            }

            // 4. Tổng học phí chưa thu (is_paid = 0)
            double unpaidTotal = databaseHelper.getUnpaidTuitionTotal(tutorId);
            if (tvTuitionTotal != null) {
                DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
                symbols.setGroupingSeparator('.');
                DecimalFormat df = new DecimalFormat("#,###", symbols);
                String formattedAmount = (unpaidTotal > 0) ? df.format(unpaidTotal) + "đ" : "0đ";
                tvTuitionTotal.setText(formattedAmount);
            }

            // 5. Buổi dạy sắp tới (chỉ lấy buổi chưa kết thúc)
            String[] upcomingInfo = databaseHelper.getUpcomingSessionInfo(tutorId, todayDate, currentTime);
            if (upcomingInfo != null) {
                if (tvUpcomingClass != null) {
                    tvUpcomingClass.setText(upcomingInfo[1] + " - " + upcomingInfo[0]);
                }
                if (tvUpcomingTime != null) {
                    tvUpcomingTime.setText(upcomingInfo[3] + " - " + upcomingInfo[4]);
                }
            } else {
                if (tvUpcomingClass != null) {
                    tvUpcomingClass.setText("Chưa có buổi dạy sắp tới");
                }
                if (tvUpcomingTime != null) {
                    tvUpcomingTime.setText("Vui lòng thêm lịch dạy ở module Lịch dạy");
                }
            }

            // 6. Công việc hôm nay (phân biệt Chấm bài vs Hạn nộp bài)
            List<String> todayTasks = databaseHelper.getTodayTaskList(tutorId, todayDate);
            if (todayTasks != null && !todayTasks.isEmpty()) {
                if (tvTaskProgress != null) {
                    tvTaskProgress.setText("0 / " + todayTasks.size() + " hoàn tất");
                }
                if (tvTodayStatus != null) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < todayTasks.size(); i++) {
                        sb.append("• ").append(todayTasks.get(i));
                        if (i < todayTasks.size() - 1) sb.append("\n");
                    }
                    tvTodayStatus.setText(sb.toString());
                    tvTodayStatus.setVisibility(View.VISIBLE);
                }
                if (tvHeaderSubtitle != null) {
                    tvHeaderSubtitle.setText("Bạn có " + todayTasks.size() + " công việc cần xử lý hôm nay.");
                }
            } else {
                if (tvTaskProgress != null) {
                    tvTaskProgress.setText("0 / 0 hoàn tất");
                }
                if (tvTodayStatus != null) {
                    tvTodayStatus.setText("Chưa có công việc cần xử lý hôm nay.");
                    tvTodayStatus.setVisibility(View.VISIBLE);
                }
                if (tvHeaderSubtitle != null) {
                    tvHeaderSubtitle.setText("Chưa có thông tin buổi dạy hôm nay.");
                }
            }

        } catch (Exception e) {
            Log.e("DashboardFragment", "Error loading SQLite statistics for tutorId " + tutorId, e);
            if (tvStudentCount != null) tvStudentCount.setText("Lỗi");
            if (tvSessionCount != null) tvSessionCount.setText("Lỗi");
            if (tvHomeworkCount != null) tvHomeworkCount.setText("Lỗi");
            if (tvTuitionTotal != null) tvTuitionTotal.setText("Lỗi");
            if (tvTodayStatus != null) tvTodayStatus.setText("Không thể truy vấn dữ liệu SQLite.");
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        updateHeaderDate();
        loadDashboardData();
    }
}