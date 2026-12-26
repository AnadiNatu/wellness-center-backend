package com.demo.wellness_center.adapter.persistence;


import com.demo.wellness_center.adapter.persistence.entity.AppointmentEntity;
import com.demo.wellness_center.adapter.persistence.mapper.AppointmentMapper;
import com.demo.wellness_center.adapter.persistence.repository.AppointmentRepository;
import com.demo.wellness_center.domain.enums.AppointmentStatus;
import com.demo.wellness_center.domain.models.Appointment;
import com.demo.wellness_center.domain.port.AppointmentPort;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.*;

@Component
@RequiredArgsConstructor
public class AppointmentAdapter implements AppointmentPort {

    // Seats are held by these statuses only. REJECTED / CANCELLED / COMPLETED release or ignore them.
    private static final List<AppointmentStatus> HOLDING = List.of(AppointmentStatus.PENDING, AppointmentStatus.APPROVED);

    private final AppointmentRepository repo;
    private final AppointmentMapper mapper;

    @Override
    public Appointment save(Appointment a) {
        return mapper.toDomain(repo.save(mapper.toEntity(a)));
    }

    @Override
    public Optional<Appointment> findById(UUID id) {
        return repo.findById(id).map(e -> mapper.toDomain(e));
    }

    @Override
    public Optional<Appointment> findByIdForUpdate(UUID id) {
        return repo.findForUpdate(id).map(e -> mapper.toDomain(e));
    }

    @Override
    public boolean existsByBookingReference(String bookingReference) {
        return repo.existsByBookingReference(bookingReference);
    }

    @Override
    public void lockSession(UUID sessionGroupId) {
        long key = sessionGroupId.getMostSignificantBits() ^ sessionGroupId.getLeastSignificantBits();
        repo.lockSession(key);
    }

    @Override
    public int reservedSeats(UUID sessionGroupId) {
        Long n = repo.reservedSeats(sessionGroupId, HOLDING);
        return n == null ? 0 : n.intValue();
    }

    @Override
    public Map<UUID, Integer> reservedBySession(UUID serviceId, LocalDate from, LocalDate to) {
        Map<UUID, Integer> result = new HashMap<>();
        for (Object[] row : repo.reservedBySession(serviceId, from, to, HOLDING)) {
            result.put((UUID) row[0], ((Number) row[1]).intValue());
        }
        return result;
    }

    @Override
    public List<Appointment> search(AppointmentStatus status, UUID serviceId, UUID userId, LocalDate date,
                                    String bookingReference, int page, int size) {
        Specification<AppointmentEntity> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (status != null) p.add(cb.equal(root.get("appointmentStatus"), status));
            if (serviceId != null) p.add(cb.equal(root.get("serviceId"), serviceId));
            if (userId != null) p.add(cb.equal(root.get("userId"), userId));
            if (date != null) p.add(cb.equal(root.get("appointmentDate"), date));
            if (bookingReference != null) p.add(cb.equal(root.get("bookingReference"), bookingReference));
            return cb.and(p.toArray(new Predicate[0]));
        };
        Sort sort = Sort.by(Sort.Order.desc("appointmentDate"), Sort.Order.desc("startTime"));
        return repo.findAll(spec, PageRequest.of(page, size, sort)).map(e -> mapper.toDomain(e)).getContent();
    }

    @Override
    public boolean existsOpenForService(UUID serviceId) {
        return repo.existsByServiceIdAndAppointmentStatusIn(serviceId, HOLDING);
    }

    @Override
    public boolean existsAnyForService(UUID serviceId) {
        return repo.existsByServiceId(serviceId);
    }

    @Override
    public List<Appointment> findApprovedOn(LocalDate date) {
        return repo.findByAppointmentDateAndAppointmentStatus(date, AppointmentStatus.APPROVED)
                .stream().map(e -> mapper.toDomain(e)).toList();
    }
}