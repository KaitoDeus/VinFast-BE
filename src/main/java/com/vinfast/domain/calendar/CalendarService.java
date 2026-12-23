package com.vinfast.domain.calendar;

import com.vinfast.domain.booking.Booking;
import com.vinfast.domain.booking.BookingRepository;
import com.vinfast.domain.claim.ServiceHistory;
import com.vinfast.domain.claim.ServiceHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class CalendarService {

    private final BookingRepository bookingRepository;
    private final ServiceHistoryRepository serviceHistoryRepository;
    private final CalendarEventRepository calendarEventRepository;

    public CalendarService(BookingRepository bookingRepository,
                           ServiceHistoryRepository serviceHistoryRepository,
                           CalendarEventRepository calendarEventRepository) {
        this.bookingRepository = bookingRepository;
        this.serviceHistoryRepository = serviceHistoryRepository;
        this.calendarEventRepository = calendarEventRepository;
    }

    @Transactional(readOnly = true)
    public List<CalendarEventDTO.EventResponse> getEvents(Integer month, Integer year, String type) {
        List<CalendarEventDTO.EventResponse> allEvents = new ArrayList<>();

        LocalDate startMonthDate;
        LocalDate endMonthDate;

        if (year != null && month != null) {
            YearMonth ym = YearMonth.of(year, month);
            startMonthDate = ym.atDay(1);
            endMonthDate = ym.atEndOfMonth();
        } else {
            startMonthDate = LocalDate.now().minusMonths(3);
            endMonthDate = LocalDate.now().plusMonths(6);
        }

        // 1. Convert Bookings to Calendar Events
        List<Booking> bookings = bookingRepository.findBookingsInRange(startMonthDate, endMonthDate);
        for (Booking b : bookings) {
            String vehicleName = b.getVehicle() != null
                    ? (b.getVehicle().getModelName() != null ? b.getVehicle().getModelName() : b.getVehicle().getModel())
                    : "VinFast";
            String clientName = b.getClient() != null ? b.getClient().getFullName() : "Khách hàng";
            String driverName = b.getDriver() != null ? b.getDriver().getFullName() : "Chưa phân công";

            allEvents.add(CalendarEventDTO.EventResponse.builder()
                    .id(b.getBookingCode())
                    .title("Hợp đồng thuê: " + vehicleName)
                    .type("RENTAL")
                    .status(b.getStatus() != null ? b.getStatus().name() : "CONFIRMED")
                    .startDate(b.getStartDate())
                    .endDate(b.getEndDate())
                    .startTime("08:00 AM")
                    .endTime("06:00 PM")
                    .vehicleId(b.getVehicle() != null ? b.getVehicle().getId() : null)
                    .vehicleName(vehicleName)
                    .customerName(clientName)
                    .driverName(driverName)
                    .notes(b.getNotes())
                    .color("#0055A5")
                    .build());
        }

        // 2. Convert Maintenance Service Histories to Calendar Events
        List<ServiceHistory> services = serviceHistoryRepository.findAll();
        for (ServiceHistory sh : services) {
            if (sh.getServiceDate() != null) {
                LocalDate serviceLocalDate = sh.getServiceDate().toLocalDate();
                if (!serviceLocalDate.isBefore(startMonthDate) && !serviceLocalDate.isAfter(endMonthDate)) {
                    String vName = sh.getVehicle() != null ? sh.getVehicle().getModel() : "VinFast";
                    allEvents.add(CalendarEventDTO.EventResponse.builder()
                            .id("SRV-" + sh.getId())
                            .title("Bảo dưỡng định kỳ: " + vName)
                            .type("MAINTENANCE")
                            .status("COMPLETED")
                            .startDate(serviceLocalDate)
                            .endDate(serviceLocalDate)
                            .startTime("09:00 AM")
                            .endTime("12:00 PM")
                            .vehicleId(sh.getVehicle() != null ? sh.getVehicle().getId() : null)
                            .vehicleName(vName)
                            .customerName(sh.getVehicle() != null && sh.getVehicle().getCustomer() != null
                                    ? sh.getVehicle().getCustomer().getFullName() : "VinFast")
                            .driverName("Kỹ thuật viên")
                            .notes(sh.getDescription())
                            .color("#F59E0B")
                            .build());
                }
            }
        }

        // 3. Load persistent manual events from PostgreSQL
        List<CalendarEvent> persisted = calendarEventRepository.findInRange(startMonthDate, endMonthDate);
        for (CalendarEvent e : persisted) {
            allEvents.add(toResponse(e));
        }

        if (type != null && !type.isBlank() && !type.equalsIgnoreCase("ALL")) {
            return allEvents.stream()
                    .filter(e -> e.getType() != null && e.getType().equalsIgnoreCase(type))
                    .collect(Collectors.toList());
        }

        return allEvents;
    }

    public CalendarEventDTO.EventResponse createEvent(CalendarEventDTO.CreateEventRequest request) {
        String eventCode = "EVT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        CalendarEvent entity = CalendarEvent.builder()
                .eventCode(eventCode)
                .title(request.getTitle())
                .type(request.getType() != null ? request.getType() : "MAINTENANCE")
                .status(request.getStatus() != null ? request.getStatus() : "CONFIRMED")
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .startTime(request.getStartTime() != null ? request.getStartTime() : "09:00 AM")
                .endTime(request.getEndTime() != null ? request.getEndTime() : "05:00 PM")
                .vehicleId(request.getVehicleId())
                .vehicleName(request.getVehicleName() != null ? request.getVehicleName() : "VinFast")
                .customerName(request.getCustomerName())
                .driverName(request.getDriverName())
                .notes(request.getNotes())
                .color(request.getColor() != null ? request.getColor() : "#10B981")
                .build();

        return toResponse(calendarEventRepository.save(entity));
    }

    public CalendarEventDTO.EventResponse updateEvent(String eventCode, CalendarEventDTO.CreateEventRequest request) {
        CalendarEvent entity = calendarEventRepository.findByEventCode(eventCode)
                .orElseThrow(() -> new IllegalArgumentException("Calendar event not found: " + eventCode));
        entity.setTitle(request.getTitle());
        if (request.getType() != null) entity.setType(request.getType());
        if (request.getStatus() != null) entity.setStatus(request.getStatus());
        entity.setStartDate(request.getStartDate());
        entity.setEndDate(request.getEndDate());
        if (request.getStartTime() != null) entity.setStartTime(request.getStartTime());
        if (request.getEndTime() != null) entity.setEndTime(request.getEndTime());
        entity.setVehicleId(request.getVehicleId());
        entity.setVehicleName(request.getVehicleName());
        entity.setCustomerName(request.getCustomerName());
        entity.setDriverName(request.getDriverName());
        entity.setNotes(request.getNotes());
        if (request.getColor() != null) entity.setColor(request.getColor());
        return toResponse(calendarEventRepository.save(entity));
    }

    public void deleteEvent(String eventCode) {
        CalendarEvent entity = calendarEventRepository.findByEventCode(eventCode)
                .orElseThrow(() -> new IllegalArgumentException("Calendar event not found: " + eventCode));
        calendarEventRepository.delete(entity);
    }

    private CalendarEventDTO.EventResponse toResponse(CalendarEvent e) {
        return CalendarEventDTO.EventResponse.builder()
                .id(e.getEventCode())
                .title(e.getTitle())
                .type(e.getType())
                .status(e.getStatus())
                .startDate(e.getStartDate())
                .endDate(e.getEndDate())
                .startTime(e.getStartTime())
                .endTime(e.getEndTime())
                .vehicleId(e.getVehicleId())
                .vehicleName(e.getVehicleName())
                .customerName(e.getCustomerName())
                .driverName(e.getDriverName())
                .notes(e.getNotes())
                .color(e.getColor())
                .build();
    }
}
