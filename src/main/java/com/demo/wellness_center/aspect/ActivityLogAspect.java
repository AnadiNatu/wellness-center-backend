package com.demo.wellness_center.aspect;

import com.demo.wellness_center.adapter.web.dto.AuthDto;
import com.demo.wellness_center.adapter.web.service.ActivityLogService;
import com.demo.wellness_center.domain.enums.UserRole;
import com.demo.wellness_center.domain.models.ActivityLog;
import com.demo.wellness_center.filter.RequestLoggingFilter;
import jakarta.servlet.http.HttpServletRequest;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 100)
@RequiredArgsConstructor
@Slf4j
public class ActivityLogAspect {

    private record Meta(String module, String action, String entityType, String description) {}

    private static final Map<String, Meta> META = new HashMap<>();

    private static void add(String method, String module, String action, String entityType, String description) {
        META.put(method, new Meta(module, action, entityType, description));
    }

    static {
        // key = ServiceClass.method
        add("AuthService.register", "AUTH", "USER_REGISTERED", "User", "User registered");
        add("AuthService.login", "AUTH", "LOGIN", "User", "Logged in with email and password");
        add("AuthService.verifyEmailOtp", "AUTH", "LOGIN", "User", "Logged in with email OTP");
        add("AuthService.verifyPhoneOtp", "AUTH", "LOGIN", "User", "Logged in with phone OTP");
        add("AuthService.loginWithGoogle", "AUTH", "LOGIN", "User", "Logged in with Google");
        add("AuthService.logout", "AUTH", "LOGOUT", "User", "Logged out");
        add("AuthService.resetPassword", "AUTH", "PASSWORD_RESET", "User", "Password reset with OTP");
        add("AuthService.changePassword", "AUTH", "PASSWORD_CHANGED", "User", "Password changed");

        add("UserService.updateProfile", "USER", "PROFILE_UPDATED", "User", "Profile updated");
        add("UserService.updatePhoto", "USER", "PROFILE_PHOTO_UPDATED", "User", "Profile photo updated");
        add("UserService.deletePhoto", "USER", "PROFILE_PHOTO_DELETED", "User", "Profile photo deleted");
        add("UserService.updatePermissions", "ADMIN", "USER_PERMISSIONS_CHANGED", "User", "Admin changed user account flags");

        add("WellnessServiceService.create", "SERVICE", "SERVICE_CREATED", "WellnessService", "Wellness service created");
        add("WellnessServiceService.update", "SERVICE", "SERVICE_UPDATED", "WellnessService", "Wellness service updated");
        add("WellnessServiceService.setActive", "SERVICE", "SERVICE_STATUS_CHANGED", "WellnessService", "Wellness service activated or deactivated");
        add("WellnessServiceService.delete", "SERVICE", "SERVICE_DELETED", "WellnessService", "Wellness service deleted");
        add("WellnessServiceService.updateImage", "SERVICE", "SERVICE_IMAGE_UPDATED", "WellnessService", "Wellness service image updated");

        add("AppointmentService.book", "APPOINTMENT", "APPOINTMENT_BOOKED", "Appointment", "Appointment booked");
        add("AppointmentService.cancelOwn", "APPOINTMENT", "APPOINTMENT_CANCELLED", "Appointment", "Appointment cancelled by customer");
        add("AppointmentService.cancelAsAdmin", "APPOINTMENT", "APPOINTMENT_CANCELLED", "Appointment", "Appointment cancelled by admin");
        add("AppointmentService.approve", "APPOINTMENT", "APPOINTMENT_APPROVED", "Appointment", "Appointment approved");
        add("AppointmentService.reject", "APPOINTMENT", "APPOINTMENT_REJECTED", "Appointment", "Appointment rejected");
        add("AppointmentService.complete", "APPOINTMENT", "APPOINTMENT_COMPLETED", "Appointment", "Appointment marked completed");
        add("AppointmentService.reschedule", "APPOINTMENT", "APPOINTMENT_RESCHEDULED", "Appointment", "Appointment rescheduled");
        add("AppointmentService.updateMeetingLink", "APPOINTMENT", "MEETING_LINK_UPDATED", "Appointment", "Meeting details updated");
        add("AppointmentService.updateNotes", "APPOINTMENT", "ADMIN_NOTES_UPDATED", "Appointment", "Internal notes updated");

        add("ReviewService.submit", "REVIEW", "REVIEW_SUBMITTED", "Review", "Review submitted");
        add("ReviewService.update", "REVIEW", "REVIEW_UPDATED", "Review", "Review edited by customer");
        add("ReviewService.approve", "REVIEW", "REVIEW_APPROVED", "Review", "Review approved");
        add("ReviewService.reject", "REVIEW", "REVIEW_REJECTED", "Review", "Review rejected");
        add("ReviewService.hide", "REVIEW", "REVIEW_HIDDEN", "Review", "Review hidden");
        add("ReviewService.reply", "REVIEW", "REVIEW_REPLIED", "Review", "Admin replied to review");

        add("ApplicationMediaService.upload", "MEDIA", "MEDIA_UPLOADED", "ApplicationMedia", "Application image uploaded");
        add("ApplicationMediaService.updateInfo", "MEDIA", "MEDIA_UPDATED", "ApplicationMedia", "Application image details updated");
        add("ApplicationMediaService.setActive", "MEDIA", "MEDIA_STATUS_CHANGED", "ApplicationMedia", "Application image activated or deactivated");
        add("ApplicationMediaService.replace", "MEDIA", "MEDIA_REPLACED", "ApplicationMedia", "Application image replaced");
        add("ApplicationMediaService.reorder", "MEDIA", "MEDIA_REORDERED", "ApplicationMedia", "Application images reordered");
        add("ApplicationMediaService.delete", "MEDIA", "MEDIA_DELETED", "ApplicationMedia", "Application image deleted");

        add("ContactService.submit", "CONTACT", "CONTACT_SUBMITTED", "Contact", "Contact enquiry submitted");
    }

    private final ActivityLogService logs;

//    @AfterReturning(pointcut = "execution(public * com.example.wellnesscenter.service.*Service.*(..))", returning = "result")
    @AfterReturning(pointcut = "within(@org.springframework.stereotype.Service *) && execution(public * *(..))", returning = "result")
    public void record(JoinPoint jp, Object result) {
        try {
            String serviceName = jp.getTarget().getClass().getSimpleName().replaceAll("Impl$", "");
            Meta meta = META.get(serviceName + "." + jp.getSignature().getName());

            UUID actorId = null;
            UserRole role = null;
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
                try {
                    actorId = UUID.fromString(auth.getName());
                    role = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))
                            ? UserRole.ADMIN : UserRole.USER;
                } catch (IllegalArgumentException ignored) {
                    // not one of our JWT principals
                }
            }

            UUID entityId = null;
            if (result instanceof AuthDto.AuthResponse ar) {          // login: the actor is the logged-in user
                actorId = ar.user().id();
                role = ar.user().role();
                entityId = actorId;
            } else if (result instanceof AuthDto.UserResponse ur && actorId == null) {   // registration
                actorId = ur.id();
                role = ur.role();
            }
            if (entityId == null) entityId = entityIdOf(result, jp.getArgs());

            ActivityLog entry = new ActivityLog();
            entry.setUserId(actorId);
            entry.setUserRole(role);
            entry.setModule(meta.module());
            entry.setAction(meta.action());
            entry.setDescription(meta.description());
            entry.setEntityType(meta.entityType());
            entry.setEntityId(entityId);
            entry.setTraceId(MDC.get(RequestLoggingFilter.TRACE_ID));
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                HttpServletRequest req = attrs.getRequest();
                entry.setIpAddress(req.getRemoteAddr());
                String ua = req.getHeader("User-Agent");
                entry.setUserAgent(ua == null ? null : ua.substring(0, Math.min(ua.length(), 500)));
            }
            logs.record(entry);   // async, never throws
        } catch (Exception e) {
            log.warn("Activity logging skipped: {}", e.getMessage());
        }
    }

    /** The id of the affected entity: the result's id() if it has one, otherwise the first UUID argument. */
    private UUID entityIdOf(Object result, Object[] args) {
        if (result != null) {
            try {
                Object v = result.getClass().getMethod("id").invoke(result);
                if (v instanceof UUID u) return u;
            } catch (ReflectiveOperationException ignored) {
                // result has no id() accessor
            }
        }
        for (Object a : args) {
            if (a instanceof UUID u) return u;
        }
        return null;
    }

}