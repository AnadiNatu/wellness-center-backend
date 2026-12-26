package com.demo.wellness_center.adapter.persistence;

import com.demo.wellness_center.adapter.persistence.entity.AppointmentEntity;
import com.demo.wellness_center.adapter.persistence.entity.UserEntity;
import com.demo.wellness_center.adapter.persistence.mapper.ActivityLogMapper;
import com.demo.wellness_center.adapter.persistence.mapper.AppointmentMapper;
import com.demo.wellness_center.adapter.persistence.mapper.UserMapper;
import com.demo.wellness_center.adapter.web.dto.CrmStatDto;
import com.demo.wellness_center.domain.enums.AppointmentStatus;
import com.demo.wellness_center.domain.enums.Scope;
import com.demo.wellness_center.domain.enums.UserRole;
import com.demo.wellness_center.domain.models.Appointment;
import com.demo.wellness_center.domain.models.User;
import com.demo.wellness_center.domain.port.ReportPort;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Component
@RequiredArgsConstructor
public class ReportAdapter implements ReportPort {

    private static final List<AppointmentStatus> VALID = List.of(
            AppointmentStatus.PENDING, AppointmentStatus.APPROVED, AppointmentStatus.COMPLETED);

    private final ActivityLogMapper activityLogMapper ;
    private final UserMapper userMapper;
    private final AppointmentMapper appointmentMapper;
    private final EntityManager em;

    // ================= customers =================

    @Override
    public List<User> searchCustomers(String query, int page, int size) {
        String text = like(query);
        TypedQuery<UserEntity> q = em.createQuery(
                "select u from UserEntity u" + customerWhere(text) + " order by u.createdAt desc", UserEntity.class);
        bindCustomer(q, text);
        return q.setFirstResult(page * size).setMaxResults(size).getResultList()
                .stream().map(e -> userMapper.toDomain(e)).toList();
    }

    @Override
    public long countCustomers(String query) {
        String text = like(query);
        TypedQuery<Long> q = em.createQuery("select count(u) from UserEntity u" + customerWhere(text), Long.class);
        bindCustomer(q, text);
        return q.getSingleResult();
    }

    @Override
    public long countCustomersSince(LocalDateTime since) {
        return em.createQuery("select count(u) from UserEntity u where u.role = :role and u.createdAt >= :since", Long.class)
                .setParameter("role", UserRole.USER).setParameter("since", since).getSingleResult();
    }

    @Override
    public List<CrmStatDto.CustomerStat> customerStats(Collection<UUID> ids) {
        if (ids != null && ids.isEmpty()) return List.of();
        String jpql = "select u.id, u.createdAt, count(a.id), "
                + "coalesce(sum(case when a.appointmentStatus = :done then 1 else 0 end), 0), max(a.appointmentDate) "
                + "from UserEntity u left join AppointmentEntity a on a.userId = u.id and a.appointmentStatus in (:valid) "
                + "where u.role = :role" + (ids == null ? "" : " and u.id in (:ids)")
                + " group by u.id, u.createdAt";
        TypedQuery<Object[]> q = em.createQuery(jpql, Object[].class)
                .setParameter("done", AppointmentStatus.COMPLETED)
                .setParameter("valid", VALID)
                .setParameter("role", UserRole.USER);
        if (ids != null) q.setParameter("ids", ids);
        return q.getResultList().stream().map(r -> new CrmStatDto.CustomerStat(
                (UUID) r[0], (LocalDateTime) r[1], ((Number) r[2]).longValue(),
                ((Number) r[3]).longValue(), (LocalDate) r[4])).toList();
    }

    // ================= appointments =================

    @Override
    public List<Appointment> appointments(UUID userId, Scope scope, int page, int size) {
        TypedQuery<AppointmentEntity> q = apptQuery("select a", true, userId, scope, AppointmentEntity.class);
        return q.setFirstResult(page * size).setMaxResults(size).getResultList()
                .stream().map(a -> appointmentMapper.toDomain(a)).toList();
    }

    @Override
    public long countAppointments(UUID userId, Scope scope) {
        return apptQuery("select count(a)", false, userId, scope, Long.class).getSingleResult();
    }

    @Override
    public Map<AppointmentStatus, Long> countByStatus(LocalDate from, LocalDate to) {
        StringBuilder jpql = new StringBuilder("select a.appointmentStatus, count(a) from AppointmentEntity a where 1 = 1");
        if (from != null) jpql.append(" and a.appointmentDate >= :f");
        if (to != null) jpql.append(" and a.appointmentDate <= :t");
        jpql.append(" group by a.appointmentStatus");
        TypedQuery<Object[]> q = em.createQuery(jpql.toString(), Object[].class);
        if (from != null) q.setParameter("f", from);
        if (to != null) q.setParameter("t", to);
        Map<AppointmentStatus, Long> out = new EnumMap<>(AppointmentStatus.class);
        for (Object[] r : q.getResultList()) out.put((AppointmentStatus) r[0], ((Number) r[1]).longValue());
        return out;
    }

    @Override
    public List<CrmStatDto.ServiceStat> servicePopularity(LocalDate from, LocalDate to) {
        return em.createQuery("select a.serviceId, count(a), coalesce(sum(a.numberOfParticipants), 0) "
                        + "from AppointmentEntity a where a.appointmentDate between :f and :t "
                        + "and a.appointmentStatus in (:valid) group by a.serviceId order by count(a) desc", Object[].class)
                .setParameter("f", from).setParameter("t", to).setParameter("valid", VALID)
                .getResultList().stream()
                .map(r -> new CrmStatDto.ServiceStat((UUID) r[0], ((Number) r[1]).longValue(), ((Number) r[2]).longValue()))
                .toList();
    }

    @Override
    public List<CrmStatDto.DayCount> bookingsPerDay(LocalDate from, LocalDate to) {
        return em.createQuery("select a.appointmentDate, count(a) from AppointmentEntity a "
                        + "where a.appointmentDate between :f and :t and a.appointmentStatus in (:valid) "
                        + "group by a.appointmentDate order by a.appointmentDate", Object[].class)
                .setParameter("f", from).setParameter("t", to).setParameter("valid", VALID)
                .getResultList().stream()
                .map(r -> new CrmStatDto.DayCount((LocalDate) r[0], ((Number) r[1]).longValue()))
                .toList();
    }

    // ================= reviews & services =================

    @Override
    public long countReviews(Boolean approved, Boolean visible) {
        StringBuilder jpql = new StringBuilder("select count(r) from ReviewEntity r where 1 = 1");
        if (approved != null) jpql.append(" and r.isApproved = :ap");
        if (visible != null) jpql.append(" and r.isVisible = :vi");
        TypedQuery<Long> q = em.createQuery(jpql.toString(), Long.class);
        if (approved != null) q.setParameter("ap", approved);
        if (visible != null) q.setParameter("vi", visible);
        return q.getSingleResult();
    }

    @Override
    public Map<Integer, Long> ratingDistribution() {
        Map<Integer, Long> out = new LinkedHashMap<>();
        for (Object[] r : em.createQuery("select r.rating, count(r) from ReviewEntity r "
                + "where r.isApproved = true and r.isVisible = true group by r.rating", Object[].class).getResultList()) {
            out.put(((Number) r[0]).intValue(), ((Number) r[1]).longValue());
        }
        return out;
    }

    @Override
    public List<CrmStatDto.ServiceRating> serviceRatings() {
        return em.createQuery("select r.serviceId, count(r), avg(r.rating) from ReviewEntity r "
                        + "where r.isApproved = true and r.isVisible = true "
                        + "group by r.serviceId order by avg(r.rating) desc", Object[].class)
                .getResultList().stream()
                .map(r -> new CrmStatDto.ServiceRating((UUID) r[0], ((Number) r[1]).longValue(), ((Number) r[2]).doubleValue()))
                .toList();
    }

    @Override
    public long countActiveServices() {
        return em.createQuery("select count(s) from WellnessServiceEntity s where s.isActive = true", Long.class)
                .getSingleResult();
    }

    // ================= helpers =================

    /** "%text%" lower-cased with LIKE wildcards removed, or null when there is no search text. */
    private String like(String q) {
        if (q == null || q.isBlank()) return null;
        return "%" + q.trim().toLowerCase().replaceAll("[%_\\\\]", "") + "%";
    }

    private String customerWhere(String text) {
        return " where u.role = :role" + (text == null ? ""
                : " and (lower(concat(u.firstName, ' ', u.lastName)) like :q or lower(u.email) like :q or u.phoneNumber like :q)");
    }

    private void bindCustomer(Query q, String text) {
        q.setParameter("role", UserRole.USER);
        if (text != null) q.setParameter("q", text);
    }

    private <T> TypedQuery<T> apptQuery(String select, boolean ordered, UUID userId, Scope scope, Class<T> type) {
        StringBuilder jpql = new StringBuilder(select).append(" from AppointmentEntity a where 1 = 1");
        Map<String, Object> params = new HashMap<>();
        if (userId != null) {
            jpql.append(" and a.userId = :uid");
            params.put("uid", userId);
        }
        String order;
        switch (scope) {
            case UPCOMING -> {
                jpql.append(" and a.appointmentStatus in (:open) and a.appointmentDate >= :today");
                params.put("open", List.of(AppointmentStatus.PENDING, AppointmentStatus.APPROVED));
                params.put("today", LocalDate.now());
                order = " order by a.appointmentDate asc, a.startTime asc";
            }
            case PREVIOUS -> {
                jpql.append(" and a.appointmentDate < :today");
                params.put("today", LocalDate.now());
                order = " order by a.appointmentDate desc, a.startTime desc";
            }
            case PENDING -> {
                jpql.append(" and a.appointmentStatus = :pending");
                params.put("pending", AppointmentStatus.PENDING);
                order = " order by a.createdAt asc";
            }
            default -> order = " order by a.appointmentDate desc, a.startTime desc";
        }
        if (ordered) jpql.append(order);
        TypedQuery<T> q = em.createQuery(jpql.toString(), type);
        for (Map.Entry<String, Object> e : params.entrySet()) q.setParameter(e.getKey(), e.getValue());
        return q;
    }
}