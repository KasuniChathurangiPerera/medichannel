
package com.medichannel.appointment.controller;

import com.medichannel.appointment.service.AppointmentService;
import com.medichannel.appointment.service.AppointmentService.BookingResult;
import com.medichannel.appointment.service.AppointmentService.CancellationResult;
import com.medichannel.appointment.dto.AppointmentResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/appointments")
@PreAuthorize("hasRole('CUSTOMER')")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(
            AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    // Book a new appointment
    @PostMapping
    public ResponseEntity<BookingResult> bookAppointment(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody BookingRequest request) {

        BookingResult result =
                appointmentService.bookAppointment(
                        userId,
                        request.sessionId(),
                        request.reason()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(result);
    }

    // Get appointments belonging to the logged-in customer
    @GetMapping("/my")
    public ResponseEntity<List<AppointmentResponse>> getMyAppointments(
            @AuthenticationPrincipal UUID userId) {

        List<AppointmentResponse> appointments =
                appointmentService.getMyAppointments(userId);

        return ResponseEntity.ok(appointments);
    }

    // Cancel own unpaid appointment
    @PostMapping("/{appointmentId}/cancel")
    public ResponseEntity<CancellationResult> cancelAppointment(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID appointmentId) {

        return ResponseEntity.ok(
                appointmentService.cancelAppointment(userId, appointmentId)
        );
    }

    // Booking request DTO
    public record BookingRequest(

            @NotNull(message = "Session ID is required.")
            UUID sessionId,

            @NotBlank(message = "Appointment reason is required.")
            @Size(max = 1000,
                    message = "Reason must not exceed 1000 characters.")
            String reason

    ) {
    }
}
