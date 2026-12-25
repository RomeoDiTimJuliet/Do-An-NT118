package com.doan.studyy.features.calendar.ui;

import android.Manifest;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S06CalendarEventsFragmentBinding;
import com.doan.studyy.features.calendar.data.CalendarEvent;
import com.doan.studyy.features.calendar.data.CalendarRepository;
import com.doan.studyy.features.calendar.data.DeviceCalendar;
import com.doan.studyy.features.calendar.data.DeviceCalendarSync;
import com.doan.studyy.features.calendar.data.CalendarSync;
import com.doan.studyy.features.calendar.viewmodel.CalendarViewModel;

import com.doan.studyy.features.calendar.data.IcsCodec;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Màn hình lịch chính (module 6): lưới tháng + danh sách sự kiện của ngày đang chọn.
 *
 * <p>Dữ liệu đọc từ {@link com.doan.studyy.features.calendar.data.CalendarRepository}
 * qua {@link CalendarViewModel}; không còn layout tĩnh từ Figma.
 *
 * <p>Màn hình này được tạo lại mỗi lần quay về từ màn tạo/sửa (xem
 * {@code goBackToCalendar()}), nên không cần cơ chế reload phức tạp. Cơ chế
 * {@code calendarReload} trong arguments vẫn được đọc đề phòng trường hợp màn
 * hình được giữ lại trong back stack.
 */
public final class CalendarEventsFragment extends BaseScreenFragment {

    private S06CalendarEventsFragmentBinding binding;
    private CalendarViewModel viewModel;

    private final CalendarDayAdapter dayAdapter = new CalendarDayAdapter();
    private final CalendarEventAdapter eventAdapter = new CalendarEventAdapter();

    /** Chỉ hỏi quyền một lần mỗi lần chạy app, để không làm phiền khi quay lại màn hình. */
    private static boolean permissionAsked;
    private boolean enableDeviceSyncAfterPermission;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        if (enableDeviceSyncAfterPermission) {
                            enableDeviceSyncAfterPermission = false;
                            if (Boolean.TRUE.equals(result.get(Manifest.permission.READ_CALENDAR))) {
                                enableDeviceSync();
                            } else if (isAdded()) {
                                Toast.makeText(requireContext(),
                                        "Cần quyền đọc lịch để lưu lịch máy lên tài khoản.",
                                        Toast.LENGTH_LONG).show();
                            }
                        }
                        syncDeviceCalendar();
                    });

    /** Giới hạn file .ics đọc vào; lịch cá nhân không cần lớn hơn. */
    private static final int MAX_ICS_BYTES = 2 * 1024 * 1024;

    private final ActivityResultLauncher<String> exportLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.CreateDocument("text/calendar"),
                    this::onExportTarget);

    private final ActivityResultLauncher<String[]> importLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.OpenDocument(),
                    this::onImportSource);

    public CalendarEventsFragment() {
    }

    /** Xuất toàn bộ lịch trong app ra file .ics do người dùng chọn nơi lưu. */
    private void setupExportImport() {
        binding.btnCalendarExport.setOnClickListener(v -> {
            if (CalendarRepository.get(requireContext()).getAll().isEmpty()) {
                toast(R.string.toast_calendar_export_empty);
                return;
            }
            exportLauncher.launch("studyy-calendar.ics");
        });
        binding.btnCalendarImport.setOnClickListener(v ->
                importLauncher.launch(new String[]{"text/calendar", "text/plain", "*/*"}));
    }

    private void onExportTarget(@Nullable android.net.Uri uri) {
        if (uri == null || !isAdded()) {
            return;
        }
        final android.content.Context app = requireContext().getApplicationContext();
        final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
        final String text = IcsCodec.export(CalendarRepository.get(app).getAll());

        new Thread(() -> {
            boolean ok;
            try (OutputStream out = app.getContentResolver().openOutputStream(uri)) {
                if (out == null) {
                    throw new IOException("Khong mo duoc noi luu");
                }
                out.write(text.getBytes(StandardCharsets.UTF_8));
                ok = true;
            } catch (IOException | RuntimeException e) {
                ok = false;
            }
            final int message = ok
                    ? R.string.toast_calendar_export_done
                    : R.string.toast_calendar_export_failed;
            main.post(() -> Toast.makeText(app, message, Toast.LENGTH_LONG).show());
        }, "ics-export").start();
    }

    private void onImportSource(@Nullable android.net.Uri uri) {
        if (uri == null || !isAdded()) {
            return;
        }
        final android.content.Context app = requireContext().getApplicationContext();
        final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());

        new Thread(() -> {
            String text = readText(app, uri);
            if (text == null) {
                main.post(() -> Toast.makeText(
                        app, R.string.toast_calendar_import_failed, Toast.LENGTH_LONG).show());
                return;
            }

            IcsCodec.Result result = IcsCodec.parse(text);
            CalendarRepository repository = CalendarRepository.get(app);

            java.util.Set<String> known = new java.util.HashSet<>();
            for (CalendarEvent existing : repository.getAll()) {
                known.add(existing.getTitle() + "|" + existing.getStartMillis());
            }

            int added = 0;
            for (CalendarEvent event : result.events) {
                if (known.add(event.getTitle() + "|" + event.getStartMillis())) {
                    repository.save(event);
                    added++;
                }
            }

            final int addedCount = added;
            final int skipped = result.skipped + (result.events.size() - added);
            main.post(() -> {
                Toast.makeText(app,
                        app.getString(R.string.toast_calendar_import_done, addedCount, skipped),
                        Toast.LENGTH_LONG).show();
                if (isAdded() && viewModel != null) {
                    viewModel.refresh();
                }
            });
        }, "ics-import").start();
    }

    /** Đọc file thành chuỗi UTF-8; null khi lỗi hoặc file quá lớn. */
    @Nullable
    private static String readText(
            @NonNull android.content.Context context, @NonNull android.net.Uri uri) {
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) {
                return null;
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
                if (out.size() > MAX_ICS_BYTES) {
                    return null;
                }
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private void toast(int message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S06CalendarEventsFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(CalendarViewModel.class);

        NavController navController = NavHostFragment.findNavController(this);

        setupCalendarGrid();
        setupEventList(navController);
        setupMonthNavigation();
        setupBackAndCreate(navController);
        setupSyncSwitch();
        setupExportImport();
        binding.srlCalendarEventsContent.setOnRefreshListener(this::refreshSources);

        observeViewModel();
    }

    @Override
    public void onResume() {
        super.onResume();

        // Quay lại từ màn tạo/sửa/xóa: đọc lại sự kiện. Dữ liệu nằm trên máy nên
        // đọc lại rất rẻ, không cần cơ chế thông báo phức tạp.
        refreshSources();
        consumeReloadFlag();

        if (!DeviceCalendar.canRead(requireContext()) && !permissionAsked) {
            permissionAsked = true;
            explainThenRequestPermission();
        }
    }

    /** Giải thích vì sao cần quyền lịch trước khi hiện hộp thoại hệ thống. */
    private void explainThenRequestPermission() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dlg_calendar_permission_title)
                .setMessage(R.string.dlg_calendar_permission_message)
                .setPositiveButton(R.string.dlg_calendar_permission_allow, (d, w) ->
                        permissionLauncher.launch(new String[]{
                                Manifest.permission.READ_CALENDAR,
                                Manifest.permission.WRITE_CALENDAR
                        }))
                .setNegativeButton(R.string.dlg_calendar_permission_later, null)
                .show();
    }

    /** Công tắc gửi lịch máy lên tài khoản: mặc định tắt, bật cần xác nhận. */
    private void setupSyncSwitch() {
        setSyncSwitch(CalendarRepository.get(requireContext()).isDeviceSyncEnabled());
        binding.swCalendarSyncDevice.setOnCheckedChangeListener(syncListener);
    }

    /** Đặt trạng thái công tắc mà không kích hoạt {@link #syncListener}. */
    private void setSyncSwitch(boolean checked) {
        if (binding == null) {
            return;
        }
        SwitchCompat toggle = binding.swCalendarSyncDevice;
        toggle.setOnCheckedChangeListener(null);
        toggle.setChecked(checked);
        toggle.setOnCheckedChangeListener(syncListener);
    }

    private final CompoundButton.OnCheckedChangeListener syncListener = (button, checked) -> {
        CalendarRepository repository = CalendarRepository.get(button.getContext());

        if (!checked) {
            repository.setDeviceSyncEnabled(false);
            return;
        }

        if (!DeviceCalendar.canRead(requireContext())) {
            setSyncSwitch(false);
            enableDeviceSyncAfterPermission = true;
            explainThenRequestPermission();
            return;
        }

        // Chưa đồng ý thì trả công tắc về vị trí cũ, không gửi gì lên server.
        setSyncSwitch(false);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dlg_calendar_sync_on_title)
                .setMessage(R.string.dlg_calendar_sync_on_message)
                .setPositiveButton(R.string.dlg_calendar_sync_on_confirm, (d, w) -> {
                    if (DeviceCalendar.canRead(requireContext())) {
                        enableDeviceSync();
                    } else {
                        enableDeviceSyncAfterPermission = true;
                        permissionLauncher.launch(new String[]{Manifest.permission.READ_CALENDAR});
                    }
                })
                .setNegativeButton(R.string.dlg_calendar_cancel, null)
                .show();
    };

    private void enableDeviceSync() {
        if (!isAdded()) {
            return;
        }
        CalendarRepository.get(requireContext()).setDeviceSyncEnabled(true);
        setSyncSwitch(true);
        refreshSources();
    }

    /** Đọc lịch thiết bị, gộp vào kho cục bộ rồi về lại màn hình. */
    private void syncDeviceCalendar() {
        if (!isAdded()) {
            return;
        }
        DeviceCalendarSync.refresh(requireContext(), () -> {
            if (viewModel != null && isAdded()) {
                viewModel.refresh();
            }
        });
    }

    private void refreshSources() {
        if (!isAdded() || viewModel == null) {
            return;
        }
        final android.content.Context app = requireContext().getApplicationContext();
        binding.srlCalendarEventsContent.setRefreshing(true);
        DeviceCalendarSync.refresh(app, () -> CalendarSync.pull(
                CalendarRepository.get(app), () -> {
                    if (viewModel != null && isAdded() && binding != null) {
                        viewModel.refresh();
                        binding.srlCalendarEventsContent.setRefreshing(false);
                    }
                }));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        viewModel = null;
    }

    // ------------------------------------------------------------------ setup

    private void setupCalendarGrid() {
        binding.rvCalendarDays.rvCalendarDays.setLayoutManager(new GridLayoutManager(requireContext(), 7));
        binding.rvCalendarDays.rvCalendarDays.setAdapter(dayAdapter);
        binding.rvCalendarDays.rvCalendarDays.setHasFixedSize(false);

        dayAdapter.setOnDayClickListener(day -> {
            viewModel.selectDay(day);
            renderMonthHeader();
        });
    }

    private void setupEventList(@NonNull NavController navController) {
        binding.rvCalendarEvents.setAdapter(eventAdapter);

        eventAdapter.setOnEventClickListener(event ->
                openAdjustScreen(navController, event));
    }

    private void setupMonthNavigation() {
        binding.btnCalendarPrevMonth.setOnClickListener(v -> {
            viewModel.previousMonth();
            renderMonthHeader();
        });

        binding.btnCalendarNextMonth.setOnClickListener(v -> {
            viewModel.nextMonth();
            renderMonthHeader();
        });

        binding.tvCalendarMonthBadge.setOnClickListener(v ->
                viewModel.selectDay(java.time.LocalDate.now()));
    }

    /**
     * Nút quay lại và nút tạo sự kiện.
     *
     * <p>Ghi đè listener do {@code BaseScreenFragment} gắn từ
     * {@code screen_registry.json}: route tĩnh không mang được ngày đang chọn,
     * nên phải tự đi kèm {@code dayEpochDay}.
     */
    private void setupBackAndCreate(@NonNull NavController navController) {
        binding.btnBack.setOnClickListener(v -> {
            // Màn lịch có thể được mở từ trang chủ (pop là đúng) hoặc là màn hình
            // gốc của graph (pop không còn gì) — khi đó đi về trang chủ.
            if (!navController.popBackStack()) {
                NavRoutes.navigate(navController, R.id.cl_home_root);
            }
        });

        binding.btnCalendarCreateEvent.setOnClickListener(v -> {
            Bundle args = new Bundle();
            java.time.LocalDate selected = viewModel.getSelectedDayValue();
            args.putLong(CalendarNavArgs.ARG_DAY_EPOCH,
                    selected == null ? -1L : selected.toEpochDay());

            NavRoutes.navigate(
                    navController,
                    R.id.cl_calendar_create_event_root,
                    null,
                    args
            );
        });
    }

    private void observeViewModel() {
        viewModel.getMonth().observe(getViewLifecycleOwner(), month -> {
            renderMonthHeader();
            submitGrid();
        });

        viewModel.getSelectedDay().observe(getViewLifecycleOwner(), day -> submitGrid());

        viewModel.getMarkedDays().observe(getViewLifecycleOwner(), marked -> submitGrid());

        viewModel.getDayEvents().observe(getViewLifecycleOwner(), events -> {
            eventAdapter.submit(events);
            renderEmptyState(events);
        });
    }

    /**
     * Đẩy trạng thái tháng/ngày/sự kiện sang lưới.
     *
     * <p>Ba LiveData thay đổi độc lập (đổi tháng, chọn ngày, thêm sự kiện) nên
     * mỗi lần một trong số chúng đổi lại vẽ lại cả lưới từ dữ liệu hiện tại;
     * adapter không tự ghép trạng thái.
     */
    private void submitGrid() {
        YearMonth month = viewModel.getMonth().getValue();
        List<java.time.LocalDate> marked = viewModel.getMarkedDays().getValue();

        if (month == null) {
            return;
        }

        dayAdapter.submit(
                month,
                viewModel.getSelectedDayValue(),
                marked == null ? java.util.Collections.<java.time.LocalDate>emptyList() : marked
        );
    }

    // ------------------------------------------------------------------ render

    private void renderMonthHeader() {
        if (binding == null) {
            return;
        }

        YearMonth month = viewModel.getMonth().getValue();
        if (month == null) {
            return;
        }

        // Dùng số tháng thay vì tên tháng lấy từ ICU: tiếng Việt của ICU là
        // "tháng 11" nên ghép với chữ "Tháng" trong string sẽ bị lặp
        // ("Tháng Tháng 11"). Số tháng ổn định trên mọi phiên bản Android.
        String label = getString(
                R.string.tv_calendar_month_title_format,
                month.getMonthValue(),
                month.getYear()
        );
        binding.tvCalendarMonthBadge.setText(label);
    }

    private void renderEmptyState(@Nullable List<CalendarEvent> events) {
        if (binding == null) {
            return;
        }

        boolean empty = events == null || events.isEmpty();
        binding.tvCalendarEmptyEvents.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvCalendarEvents.setVisibility(empty ? View.GONE : View.VISIBLE);

        if (!empty) {
            return;
        }

        // Hôm nay: "Hiện chưa có sự kiện nào"; ngày khác: "Ngày này chưa có sự
        // kiện" — người dùng biết ngày đó trống dữ liệu chứ không phải app lỗi.
        LocalDate selected = viewModel.getSelectedDayValue();
        boolean isToday = selected == null || selected.equals(LocalDate.now());
        binding.tvCalendarEmptyEvents.setText(isToday
                ? R.string.tv_calendar_events_empty
                : R.string.tv_calendar_events_empty_day);
    }

    // ---------------------------------------------------------------- routing

    /** Mở màn điều chỉnh với id của sự kiện được bấm. */
    private void openAdjustScreen(
            @NonNull NavController navController,
            @NonNull CalendarEvent event
    ) {
        Bundle args = new Bundle();
        args.putString(CalendarNavArgs.ARG_EVENT_ID, event.getId());

        NavRoutes.navigate(
                navController,
                R.id.cl_calendar_adjust_root,
                null,
                args
        );
    }

    /**
     * Đọc cờ {@code calendarReload} do màn tạo/sửa đặt vào {@code savedStateHandle}
     * của chính màn hình này. Chỉ là lưới an toàn: {@link #onResume()} đã refresh.
     */
    private void consumeReloadFlag() {
        NavController navController = NavHostFragment.findNavController(this);
        SavedStateHandle handle = CalendarHandles.find(
                navController, R.id.cl_calendar_events_root);

        if (handle == null) {
            return;
        }

        Boolean reload = handle.get(CalendarNavArgs.RESULT_RELOAD);
        if (Boolean.TRUE.equals(reload)) {
            handle.remove(CalendarNavArgs.RESULT_RELOAD);
            viewModel.refresh();
        }
    }
}
