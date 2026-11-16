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
import com.doan.studyy.features.calendar.viewmodel.CalendarViewModel;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Man hinh lich chinh (module 6): luoi thang + danh sach su kien cua ngay dang chon.
 *
 * <p>Du lieu doc tu {@link com.doan.studyy.features.calendar.data.CalendarRepository}
 * qua {@link CalendarViewModel}; khong con layout tinh tu Figma.
 *
 * <p>Man hinh nay duoc tao lai moi lan quay ve tu man tao/sua (xem
 * {@code goBackToCalendar()}), nen khong can co che reload phuc tap. Co che
 * {@code calendarReload} trong arguments van duoc doc de phong truong hop man
 * hinh duoc giu lai trong back stack.
 */
public final class CalendarEventsFragment extends BaseScreenFragment {

    private S06CalendarEventsFragmentBinding binding;
    private CalendarViewModel viewModel;

    private final CalendarDayAdapter dayAdapter = new CalendarDayAdapter();
    private final CalendarEventAdapter eventAdapter = new CalendarEventAdapter();

    /** Chi hoi quyen mot lan moi lan chay app, de khong lam phien khi quay lai man hinh. */
    private static boolean permissionAsked;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> syncDeviceCalendar());

    public CalendarEventsFragment() {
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

        observeViewModel();
    }

    @Override
    public void onResume() {
        super.onResume();

        // Quay lai tu man tao/sua/xoa: doc lai su kien. Du lieu nam tren may nen
        // doc lai rat re, khong can co che thong bao phuc tap.
        if (viewModel != null) {
            viewModel.refresh();
        }
        consumeReloadFlag();

        if (DeviceCalendar.canRead(requireContext())) {
            syncDeviceCalendar();
        } else if (!permissionAsked) {
            permissionAsked = true;
            explainThenRequestPermission();
        }
    }

    /** Giai thich vi sao can quyen lich truoc khi hien hop thoai he thong. */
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

    /** Cong tat gui lich may len tai khoan: mac dinh tat, bat can xac nhan. */
    private void setupSyncSwitch() {
        setSyncSwitch(CalendarRepository.get(requireContext()).isDeviceSyncEnabled());
        binding.swCalendarSyncDevice.setOnCheckedChangeListener(syncListener);
    }

    /** Dat trang thai cong tat ma khong kich hoat {@link #syncListener}. */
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

        // Chua dong y thi tra cong tat ve vi tri cu, khong gui gi len server.
        setSyncSwitch(false);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dlg_calendar_sync_on_title)
                .setMessage(R.string.dlg_calendar_sync_on_message)
                .setPositiveButton(R.string.dlg_calendar_sync_on_confirm, (d, w) -> {
                    repository.setDeviceSyncEnabled(true);
                    setSyncSwitch(true);
                })
                .setNegativeButton(R.string.dlg_calendar_cancel, null)
                .show();
    };

    /** Doc lich thiet bi, gop vao kho cuc bo roi ve lai man hinh. */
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
     * Nut quay lai va nut tao su kien.
     *
     * <p>Ghi de listener do {@code BaseScreenFragment} gan tu
     * {@code screen_registry.json}: route tinh khong mang duoc ngay dang chon,
     * nen phai tu di kem {@code dayEpochDay}.
     */
    private void setupBackAndCreate(@NonNull NavController navController) {
        binding.btnBack.setOnClickListener(v -> {
            // Man lich co the duoc mo tu trang chu (pop la dung) hoac la man hinh
            // goc cua graph (pop khong con gi) — khi do di ve trang chu.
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
     * Day trang thai thang/ngay/su kien sang luoi.
     *
     * <p>Ba LiveData thay doi doc lap (doi thang, chon ngay, them su kien) nen
     * moi lan mot trong so chung doi lai ve lai ca luoi tu du lieu hien tai;
     * adapter khong tu ghep trang thai.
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

        // Dung so thang thay vi ten thang lay tu ICU: tieng Viet cua ICU la
        // "thang 11" nen ghep voi chu "Thang" trong string se bi lap
        // ("Thang Thang 11"). So thang on dinh tren moi phien ban Android.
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

        // Hom nay: "Hien chua co su kien nao"; ngay khac: "Ngay nay chua co su
        // kien" — nguoi dung biet ngay do trong du lieu chu khong phai app loi.
        LocalDate selected = viewModel.getSelectedDayValue();
        boolean isToday = selected == null || selected.equals(LocalDate.now());
        binding.tvCalendarEmptyEvents.setText(isToday
                ? R.string.tv_calendar_events_empty
                : R.string.tv_calendar_events_empty_day);
    }

    // ---------------------------------------------------------------- routing

    /** Mo man dieu chinh voi id cua su kien duoc bam. */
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
     * Doc co {@code calendarReload} do man tao/sua dat vao {@code savedStateHandle}
     * cua chinh man hinh nay. Chi la luoi an toan: {@link #onResume()} da refresh.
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