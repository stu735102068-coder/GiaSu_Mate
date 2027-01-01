package com.example.giasumate.fragment;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.giasumate.AddEditSessionActivity;
import com.example.giasumate.FirebaseSyncHelperManager;
import com.example.giasumate.MainActivity;
import com.example.giasumate.R;
import com.example.giasumate.Session;
import com.example.giasumate.activity.HomeworkDetailActivity;
import com.example.giasumate.cloud.SyncManager;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Homework;
import com.example.giasumate.model.HomeworkRules;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tuition;
import com.example.giasumate.model.Tutor;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DashboardFragment extends Fragment {

    private TextView tvHeaderDate;
    private TextView tvWelcomeName;
    private TextView tvStudentCount;
    private TextView tvSessionCount;
    private TextView tvHomeworkCount;
    private TextView tvTuitionTotal;
    private TextView tvUpcomingClass;
    private TextView tvUpcomingTime;
    private TextView tvBadgeUpcoming;
    private TextView tvTaskProgress;
    private TextView tvTodayStatus;
    private LinearLayout layoutTasksContainer;
    private Button btnSyncFirebase;
    private Button btnLogout;
    private ImageView imgNotificationBell;

    private DatabaseHelper databaseHelper;
    private FirebaseAuth firebaseAuth;
    private FirebaseSyncHelperManager firebaseSync;

    private static class DashboardTaskItem {
        static final int TYPE_SESSION = 1;
        static final int TYPE_TUITION = 2;
        static final int TYPE_HOMEWORK = 3;

        int type;
        int id;
        String title;
        String subtitle;
        boolean isCompleted;
        Object rawObject;

        DashboardTaskItem(int type, int id, String title, String subtitle, boolean isCompleted, Object rawObject) {
            this.type = type;
            this.id = id;
            this.title = title;
            this.subtitle = subtitle;
            this.isCompleted = isCompleted;
            this.rawObject = rawObject;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);

        firebaseAuth = FirebaseAuth.getInstance();
        if (getContext() != null) {
            databaseHelper = new DatabaseHelper(getContext());
            firebaseSync = new FirebaseSyncHelperManager(getContext());
        }

        tvHeaderDate = view.findViewById(R.id.tvHeaderDate);
        tvWelcomeName = view.findViewById(R.id.tvWelcomeName);
        tvStudentCount = view.findViewById(R.id.tvStudentCount);
        tvSessionCount = view.findViewById(R.id.tvSessionCount);
        tvHomeworkCount = view.findViewById(R.id.tvHomeworkCount);
        tvTuitionTotal = view.findViewById(R.id.tvTuitionTotal);
        tvUpcomingClass = view.findViewById(R.id.tvUpcomingClass);
        tvUpcomingTime = view.findViewById(R.id.tvUpcomingTime);
        tvBadgeUpcoming = view.findViewById(R.id.tvBadgeUpcoming);
        tvTaskProgress = view.findViewById(R.id.tvTaskProgress);
        tvTodayStatus = view.findViewById(R.id.tvTodayStatus);
        layoutTasksContainer = view.findViewById(R.id.layoutTasksContainer);

        btnSyncFirebase = view.findViewById(R.id.btnSyncFirebase);
        btnLogout = view.findViewById(R.id.btnLogout);
        imgNotificationBell = view.findViewById(R.id.imgNotificationBell);

        // Chuyển sang tab Lịch dạy khi bấm vào card Buổi dạy sắp tới
        View.OnClickListener goToScheduleListener = v -> {
            if (getActivity() != null) {
                BottomNavigationView nav = getActivity().findViewById(R.id.bottom_navigation);
                if (nav != null) {
                    nav.setSelectedItemId(R.id.nav_schedule);
                }
            }
        };

        if (tvUpcomingClass != null) {
            View parentCard = (View) tvUpcomingClass.getParent().getParent();
            if (parentCard != null) {
                parentCard.setOnClickListener(goToScheduleListener);
            }
        }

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

        SimpleDateFormat sdfIso = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat sdfDisplay = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        SimpleDateFormat sdfTime = new SimpleDateFormat("HH:mm", Locale.getDefault());
        Calendar calendar = Calendar.getInstance();

        String todayIso = sdfIso.format(calendar.getTime());
        String todayDisplay = sdfDisplay.format(calendar.getTime());
        String currentTime = sdfTime.format(calendar.getTime());

        Calendar calMon = (Calendar) calendar.clone();
        calMon.setFirstDayOfWeek(Calendar.MONDAY);
        calMon.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        String weekStart = sdfIso.format(calMon.getTime());

        Calendar calSun = (Calendar) calendar.clone();
        calSun.setFirstDayOfWeek(Calendar.MONDAY);
        calSun.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY);
        String weekEnd = sdfIso.format(calSun.getTime());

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

            // 5. Buổi dạy sắp tới
            String[] upcomingInfo = databaseHelper.getUpcomingSessionInfo(tutorId, todayIso, todayDisplay, currentTime);
            if (upcomingInfo != null) {
                if (tvUpcomingClass != null) {
                    tvUpcomingClass.setText(upcomingInfo[1] + " - " + upcomingInfo[0]);
                }
                if (tvUpcomingTime != null) {
                    tvUpcomingTime.setText("Thời gian: " + upcomingInfo[3] + " - " + upcomingInfo[4] + " (" + upcomingInfo[2] + ")");
                }
                if (tvBadgeUpcoming != null) {
                    tvBadgeUpcoming.setText(upcomingInfo[5]);
                }
            } else {
                if (tvUpcomingClass != null) {
                    tvUpcomingClass.setText("Chưa có buổi dạy sắp tới");
                }
                if (tvUpcomingTime != null) {
                    tvUpcomingTime.setText("Nhấn để thêm lịch dạy ở tab Lịch dạy");
                }
                if (tvBadgeUpcoming != null) {
                    tvBadgeUpcoming.setText("SẮP TỚI");
                }
            }

            // 6. Tổng hợp danh sách Công việc tương tác cho Dashboard
            loadInteractiveTasks(tutorId, todayIso, todayDisplay);

        } catch (Exception e) {
            Log.e("DashboardFragment", "Error loading SQLite statistics for tutorId " + tutorId, e);
            if (tvStudentCount != null) tvStudentCount.setText("Lỗi");
            if (tvSessionCount != null) tvSessionCount.setText("Lỗi");
            if (tvHomeworkCount != null) tvHomeworkCount.setText("Lỗi");
            if (tvTuitionTotal != null) tvTuitionTotal.setText("Lỗi");
        }
    }

    private void loadInteractiveTasks(int tutorId, String todayIso, String todayDisplay) {
        List<DashboardTaskItem> taskList = new ArrayList<>();

        // 1. Buổi dạy trong ngày (hôm nay)
        List<Session> todayLegacySessions = databaseHelper.getSessionsByDateAndStatus(tutorId, todayIso, "Tất cả");
        if (todayLegacySessions == null || todayLegacySessions.isEmpty()) {
            todayLegacySessions = databaseHelper.getSessionsByDateAndStatus(tutorId, todayDisplay, "Tất cả");
        }
        if (todayLegacySessions != null) {
            for (Session s : todayLegacySessions) {
                if (!"Đã hủy".equalsIgnoreCase(s.getStatus())) {
                    boolean isTaught = "Đã dạy".equalsIgnoreCase(s.getStatus());
                    boolean isMakeup = "Nghỉ bù".equalsIgnoreCase(s.getStatus());
                    boolean isProcessed = isTaught || isMakeup; // Cả Đã dạy và Nghỉ bù đều được tính là công việc đã xử lý hôm nay

                    String title = "Dạy lớp " + s.getSubject() + " - " + s.getStudentName();
                    String statusTag = isTaught ? " · Đã dạy (Tính học phí)" : (isMakeup ? " · Nghỉ bù (Chưa tính học phí)" : " · Chưa điểm danh");
                    String subtitle = "Khung giờ: " + s.getStartTime() + " - " + s.getEndTime() + statusTag;

                    taskList.add(new DashboardTaskItem(DashboardTaskItem.TYPE_SESSION, s.getId(), title, subtitle, isProcessed, s));
                }
            }
        }

        // 2. Bài tập chờ chấm
        List<Homework> homeworks = databaseHelper.getHomeworksByTutor(tutorId);
        if (homeworks != null) {
            for (Homework hw : homeworks) {
                if (HomeworkRules.STATUS_SUBMITTED.equals(hw.getStatus())) {
                    Student student = databaseHelper.getStudentById(hw.getStudentId());
                    String name = student != null ? student.getFullName() : "Học sinh";
                    String title = "Chấm bài: " + hw.getTitle() + " của " + name;
                    String subtitle = "Hạn nộp: " + hw.getDeadline() + " · Đang chờ chấm";
                    taskList.add(new DashboardTaskItem(DashboardTaskItem.TYPE_HOMEWORK, hw.getHomework_id(), title, subtitle, false, hw));
                }
            }
        }

        // 3. Học phí chưa thu
        List<Tuition> tuitions = databaseHelper.getTuitionsByTutor(tutorId);
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        if (tuitions != null) {
            for (Tuition t : tuitions) {
                if (t.getIsPaid() == 0 && t.getTotalAmount() > 0) {
                    Student student = databaseHelper.getStudentById(t.getStudentId());
                    String name = student != null ? student.getFullName() : "Học sinh";
                    String title = "Thu học phí kỳ " + t.getMonthYear() + " - " + name;
                    String subtitle = "Số tiền: " + nf.format(Math.round(t.getTotalAmount())) + "đ · Chưa thu";
                    taskList.add(new DashboardTaskItem(DashboardTaskItem.TYPE_TUITION, t.getTuition_id(), title, subtitle, false, t));
                }
            }
        }

        // Đếm số lượng hoàn thành
        int totalCount = taskList.size();
        int completedCount = 0;
        for (DashboardTaskItem item : taskList) {
            if (item.isCompleted) completedCount++;
        }

        if (tvTaskProgress != null) {
            tvTaskProgress.setText(completedCount + " / " + totalCount + " hoàn tất");
        }

        if (taskList.isEmpty()) {
            if (tvTodayStatus != null) {
                tvTodayStatus.setText("Không có công việc cần làm");
                tvTodayStatus.setVisibility(View.VISIBLE);
            }
            if (layoutTasksContainer != null) {
                layoutTasksContainer.setVisibility(View.GONE);
                layoutTasksContainer.removeAllViews();
            }
        } else {
            if (tvTodayStatus != null) {
                tvTodayStatus.setVisibility(View.GONE);
            }
            if (layoutTasksContainer != null) {
                layoutTasksContainer.setVisibility(View.VISIBLE);
                renderTaskRows(taskList);
            }
        }
    }

    private void renderTaskRows(List<DashboardTaskItem> taskList) {
        if (layoutTasksContainer == null || getContext() == null) return;
        layoutTasksContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(getContext());

        for (int i = 0; i < taskList.size(); i++) {
            DashboardTaskItem item = taskList.get(i);
            View row = inflater.inflate(R.layout.item_dashboard_task, layoutTasksContainer, false);

            CheckBox cbTaskStatus = row.findViewById(R.id.cbTaskStatus);
            TextView tvTaskTitle = row.findViewById(R.id.tvTaskTitle);
            TextView tvTaskSubtitle = row.findViewById(R.id.tvTaskSubtitle);

            tvTaskTitle.setText(item.title);
            tvTaskSubtitle.setText(item.subtitle);
            cbTaskStatus.setChecked(item.isCompleted);

            if (item.isCompleted) {
                tvTaskTitle.setPaintFlags(tvTaskTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                tvTaskTitle.setTextColor(Color.parseColor("#94A3B8"));
                cbTaskStatus.setButtonTintList(ColorStateList.valueOf(Color.parseColor("#16A34A")));
            } else {
                tvTaskTitle.setPaintFlags(tvTaskTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                tvTaskTitle.setTextColor(Color.parseColor("#1A202C"));
            }

            View.OnClickListener taskClickListener = v -> handleTaskClick(item);
            row.setOnClickListener(taskClickListener);

            layoutTasksContainer.addView(row);

            if (i < taskList.size() - 1) {
                View divider = new View(getContext());
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
                lp.setMargins(0, 4, 0, 4);
                divider.setLayoutParams(lp);
                divider.setBackgroundColor(Color.parseColor("#F1F5F9"));
                layoutTasksContainer.addView(divider);
            }
        }
    }

    private void handleTaskClick(DashboardTaskItem item) {
        if (item.type == DashboardTaskItem.TYPE_SESSION) {
            Session legacySession = (Session) item.rawObject;
            showAttendanceDialogForTask(legacySession);
        } else if (item.type == DashboardTaskItem.TYPE_TUITION) {
            Tuition tuition = (Tuition) item.rawObject;
            showTuitionConfirmationDialog(tuition, item.title);
        } else if (item.type == DashboardTaskItem.TYPE_HOMEWORK) {
            Homework hw = (Homework) item.rawObject;
            Intent intent = new Intent(requireContext(), HomeworkDetailActivity.class);
            intent.putExtra(HomeworkDetailActivity.EXTRA_ASSIGNMENT_KEY, HomeworkRules.assignmentKeyOf(hw));
            intent.putExtra(HomeworkDetailActivity.EXTRA_FOCUS_HOMEWORK_ID, hw.getHomework_id());
            startActivity(intent);
        }
    }

    private void showAttendanceDialogForTask(Session legacySession) {
        if (getContext() == null || legacySession == null) return;

        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_attendance, null, false);
        RadioGroup rgStatus = dialogView.findViewById(R.id.rgStatus);
        RadioButton rbCompleted = dialogView.findViewById(R.id.rbCompleted);
        RadioButton rbMakeup = dialogView.findViewById(R.id.rbMakeup);
        View layoutLessonSection = dialogView.findViewById(R.id.layoutLessonSection);
        View layoutMakeupSection = dialogView.findViewById(R.id.layoutMakeupSection);
        EditText edtLessonContent = dialogView.findViewById(R.id.edtLessonContent);
        EditText edtFeedback = dialogView.findViewById(R.id.edtFeedback);
        Spinner spReason = dialogView.findViewById(R.id.spReason);
        EditText edtReason = dialogView.findViewById(R.id.edtReason);

        List<String> reasons = new ArrayList<>();
        reasons.add("Học sinh bận");
        reasons.add("Gia sư bận");
        reasons.add("Nghỉ lễ");
        reasons.add("Lý do khác");
        ArrayAdapter<String> reasonAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, reasons);
        reasonAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        if (spReason != null) {
            spReason.setAdapter(reasonAdapter);
        }

        boolean isInitiallyMakeup = "Nghỉ bù".equalsIgnoreCase(legacySession.getStatus());
        if (isInitiallyMakeup) {
            rbMakeup.setChecked(true);
            layoutLessonSection.setVisibility(View.GONE);
            layoutMakeupSection.setVisibility(View.VISIBLE);
        } else {
            rbCompleted.setChecked(true);
            layoutLessonSection.setVisibility(View.VISIBLE);
            layoutMakeupSection.setVisibility(View.GONE);
        }

        rgStatus.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbMakeup) {
                layoutLessonSection.setVisibility(View.GONE);
                layoutMakeupSection.setVisibility(View.VISIBLE);
            } else {
                layoutLessonSection.setVisibility(View.VISIBLE);
                layoutMakeupSection.setVisibility(View.GONE);
            }
        });

        if (legacySession.getLessonContent() != null && !legacySession.getLessonContent().isEmpty()) {
            edtLessonContent.setText(legacySession.getLessonContent());
        }
        if (legacySession.getFeedback() != null && !legacySession.getFeedback().isEmpty()) {
            edtFeedback.setText(legacySession.getFeedback());
        }

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setPositiveButton("Lưu trạng thái", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            boolean isMakeup = rbMakeup.isChecked();
            String newStatus = isMakeup ? "Nghỉ bù" : "Đã dạy";
            String lessonContent = edtLessonContent.getText().toString().trim();
            String feedback = edtFeedback.getText().toString().trim();

            if (!isMakeup && lessonContent.isEmpty()) {
                Toast.makeText(requireContext(), "Vui lòng nhập nội dung bài giảng cho buổi đã dạy!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (isMakeup) {
                String selectedReason = spReason != null ? spReason.getSelectedItem().toString() : "Học sinh bận";
                String note = edtReason != null ? edtReason.getText().toString().trim() : "";
                feedback = "Nghỉ bù (" + selectedReason + (note.isEmpty() ? "" : " - " + note) + ")";
            }

            int rows = databaseHelper.updateSessionAttendance(legacySession.getId(), newStatus, lessonContent, feedback);
            if (rows > 0) {
                legacySession.setStatus(newStatus);
                legacySession.setLessonContent(lessonContent);
                legacySession.setFeedback(feedback);

                if (firebaseSync != null) {
                    firebaseSync.syncUpdate(legacySession, null);
                }

                dialog.dismiss();
                loadDashboardData();

                if (isMakeup) {
                    showMakeupPromptDialog(legacySession);
                } else {
                    Toast.makeText(requireContext(), "Đã cập nhật trạng thái Đã dạy (Đã tính học phí)", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(requireContext(), "Cập nhật buổi dạy thất bại!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showMakeupPromptDialog(Session legacySession) {
        if (getContext() == null || legacySession == null) return;

        new AlertDialog.Builder(requireContext())
                .setTitle("Ghi nhận Nghỉ bù thành công")
                .setMessage("Buổi học đã được ghi nhận Nghỉ bù (chưa tính học phí).\n\nBạn có muốn tạo lịch cho buổi học bù mới ngay bây giờ không?")
                .setPositiveButton("Tạo lịch học bù", (dialog, which) -> {
                    Intent intent = new Intent(requireContext(), AddEditSessionActivity.class);
                    intent.putExtra("IS_MAKEUP_SESSION", true);
                    intent.putExtra("ORIGINAL_SESSION_ID", legacySession.getId());
                    intent.putExtra("STUDENT_NAME", legacySession.getStudentName());
                    intent.putExtra("SUBJECT", legacySession.getSubject());
                    intent.putExtra("ADDRESS", legacySession.getAddress());
                    startActivity(intent);
                })
                .setNegativeButton("Để sau", null)
                .show();
    }

    private void showTuitionConfirmationDialog(Tuition tuition, String taskTitle) {
        if (getContext() == null || tuition == null) return;

        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        String amountText = nf.format(Math.round(tuition.getTotalAmount())) + "đ";

        new AlertDialog.Builder(requireContext())
                .setTitle("Xác nhận thu học phí")
                .setMessage("Bạn đã nhận số tiền " + amountText + " của khoản '" + taskTitle + "' chưa?")
                .setPositiveButton("Xác nhận đã thu", (dialog, which) -> {
                    String today = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
                    tuition.setIsPaid(1);
                    tuition.setPaidDate(today);

                    long rowId = databaseHelper.insertOrUpdateTuition(tuition);
                    if (rowId > 0) {
                        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
                        if (currentUser != null) {
                            new SyncManager(databaseHelper).syncTuition(currentUser.getUid(), tuition);
                        }
                        Toast.makeText(requireContext(), "Đã xác nhận thu học phí thành công!", Toast.LENGTH_SHORT).show();
                        loadDashboardData();
                    } else {
                        Toast.makeText(requireContext(), "Cập nhật học phí thất bại!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Hủy (Chưa thu)", null)
                .show();
    }

    @Override
    public void onResume() {
        super.onResume();
        updateHeaderDate();
        loadDashboardData();
    }
}
