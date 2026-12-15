package com.yunshu.zhixue.modules.content.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.api.PageResult;
import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.common.time.TimeUtil;
import com.yunshu.zhixue.modules.content.dto.CourseQuery;
import com.yunshu.zhixue.modules.content.dto.CourseRequest;
import com.yunshu.zhixue.modules.content.dto.CourseResponse;
import com.yunshu.zhixue.modules.content.dto.OrderRequest;
import com.yunshu.zhixue.modules.content.dto.ReviewRequest;
import com.yunshu.zhixue.modules.content.dto.StatusResponse;
import com.yunshu.zhixue.modules.content.entity.Course;
import com.yunshu.zhixue.modules.content.entity.LearningStage;
import com.yunshu.zhixue.modules.content.mapper.ContentQueryMapper;
import com.yunshu.zhixue.modules.content.mapper.CourseMapper;
import com.yunshu.zhixue.modules.content.mapper.LearningStageMapper;
import com.yunshu.zhixue.modules.content.mapper.row.ContentCourseRow;
import com.yunshu.zhixue.modules.identity.entity.FileAsset;
import com.yunshu.zhixue.modules.identity.mapper.FileAssetMapper;
import com.yunshu.zhixue.modules.identity.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourseService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_TAGS = 20;
    private static final int MAX_TAG_LENGTH = 50;
    private static final Set<String> STATUSES = Set.of("draft", "pending", "approved", "online", "offline");

    private final CourseMapper courseMapper;
    private final LearningStageMapper stageMapper;
    private final ContentQueryMapper queryMapper;
    private final FileAssetMapper fileAssetMapper;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public PageResult<CourseResponse> list(CourseQuery query) {
        PageWindow window = PageWindow.of(query.page(), query.pageSize());
        String status = normalizeStatus(query.status());
        String difficulty = normalizeDifficultyFilter(query.difficulty());
        String keyword = StringUtils.hasText(query.keyword()) ? query.keyword().trim() : null;
        long total = queryMapper.countCourses(status, query.stageId(), query.directionId(),
                difficulty, keyword);
        List<CourseResponse> items = queryMapper
                .selectCourses(status, query.stageId(), query.directionId(), difficulty, keyword,
                        window.offset(), window.pageSize())
                .stream().map(this::toResponse).toList();
        return PageResult.of(items, total, window.page(), window.pageSize());
    }

    public CourseResponse detail(Long id) {
        ContentCourseRow row = queryMapper.selectCourseById(id);
        if (row == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "课程不存在");
        }
        return toResponse(row);
    }

    @Transactional
    public CourseResponse create(CourseRequest request, AuthPrincipal principal,
                                 HttpServletRequest httpRequest) {
        requireStage(request.stageId());
        NormalizedCourse normalized = normalize(request);
        assertNameUnique(request.stageId(), normalized.name(), null);

        Course course = new Course();
        apply(course, request.stageId(), normalized);
        course.setStatus("draft");
        course.setCreatedBy(principal.id());
        course.setUpdatedBy(principal.id());
        try {
            courseMapper.insert(course);
        } catch (DuplicateKeyException ex) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "同一阶段下课程名称已存在");
        }
        audit(principal, "create", course.getId(), Map.of("status", "draft"), httpRequest);
        return detail(course.getId());
    }

    @Transactional
    public CourseResponse update(Long id, CourseRequest request, AuthPrincipal principal,
                                 HttpServletRequest httpRequest) {
        Course target = requireCourse(id);
        assertUpdatedAt(target, request.updatedAt());
        requireStage(request.stageId());
        NormalizedCourse normalized = normalize(request);
        assertNameUnique(request.stageId(), normalized.name(), id);

        String nextStatus = Set.of("pending", "approved", "online").contains(target.getStatus())
                ? "draft" : target.getStatus();
        LambdaUpdateWrapper<Course> update = new LambdaUpdateWrapper<>();
        update.eq(Course::getId, id)
                .eq(Course::getUpdatedAt, target.getUpdatedAt())
                .set(Course::getStageId, request.stageId())
                .set(Course::getName, normalized.name())
                .set(Course::getDescription, normalized.description())
                .set(Course::getCoverUrl, normalized.coverUrl())
                .set(Course::getCoverFileId, normalized.coverFileId())
                .set(Course::getBilibiliUrl, normalized.bilibiliUrl())
                .set(Course::getBvid, normalized.bvid())
                .set(Course::getDurationSeconds, normalized.durationSeconds())
                .set(Course::getVideoCount, normalized.videoCount())
                .set(Course::getUpName, normalized.upName())
                .set(Course::getDifficulty, normalized.difficulty())
                .set(Course::getTagsJson, normalized.tagsJson())
                .set(Course::getIsRequired, normalized.isRequired())
                .set(Course::getSortOrder, normalized.sortOrder())
                .set(Course::getRejectReason, null)
                .set(Course::getUpdatedBy, principal.id());
        if (!nextStatus.equals(target.getStatus())) {
            update.set(Course::getStatus, nextStatus);
        }
        try {
            if (courseMapper.update(null, update) == 0) {
                throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "数据已被修改，请刷新后重试");
            }
        } catch (DuplicateKeyException ex) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "同一阶段下课程名称已存在");
        }
        audit(principal, "update", id, Map.of("status", nextStatus), httpRequest);
        return detail(id);
    }

    @Transactional
    public StatusResponse submitReview(Long id, AuthPrincipal principal, HttpServletRequest request) {
        Course target = requireCourse(id);
        if (!"draft".equals(target.getStatus()) && !"offline".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT,
                    "只有草稿或已下架课程可以提交审核");
        }
        LambdaUpdateWrapper<Course> update = new LambdaUpdateWrapper<>();
        update.eq(Course::getId, id)
                .eq(Course::getStatus, target.getStatus())
                .set(Course::getStatus, "pending")
                .set(Course::getRejectReason, null)
                .set(Course::getUpdatedBy, principal.id());
        if (courseMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "课程状态已变化，请刷新后重试");
        }
        audit(principal, "submit_review", id, Map.of("status", "pending"), request);
        return new StatusResponse("pending");
    }

    @Transactional
    public StatusResponse review(Long id, ReviewRequest request, AuthPrincipal principal,
                                 HttpServletRequest httpRequest) {
        Course target = requireCourse(id);
        if (!"pending".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "只有待审核课程可以审核");
        }
        String decision = normalizeDecision(request.decision());
        String nextStatus = "approve".equals(decision) ? "approved" : "draft";
        String reason = null;
        if ("reject".equals(decision)) {
            if (!StringUtils.hasText(request.reason())) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "驳回时必须填写原因");
            }
            reason = request.reason().trim();
        }
        LambdaUpdateWrapper<Course> update = new LambdaUpdateWrapper<>();
        update.eq(Course::getId, id)
                .eq(Course::getStatus, "pending")
                .set(Course::getStatus, nextStatus)
                .set(Course::getReviewedBy, principal.id())
                .set(Course::getReviewedAt, LocalDateTime.now(TimeUtil.SHANGHAI))
                .set(Course::getRejectReason, reason)
                .set(Course::getUpdatedBy, principal.id());
        if (courseMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "课程状态已变化，请刷新后重试");
        }
        audit(principal, "review", id, Map.of("decision", decision, "status", nextStatus), httpRequest);
        return new StatusResponse(nextStatus);
    }

    @Transactional
    public StatusResponse publish(Long id, AuthPrincipal principal, HttpServletRequest request) {
        Course target = requireCourse(id);
        if (!"approved".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT,
                    "只有审核通过、待上架的课程可以上架");
        }
        LambdaUpdateWrapper<Course> update = new LambdaUpdateWrapper<>();
        update.eq(Course::getId, id)
                .eq(Course::getStatus, "approved")
                .set(Course::getStatus, "online")
                .set(Course::getUpdatedBy, principal.id());
        if (courseMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "课程状态已变化，请刷新后重试");
        }
        audit(principal, "publish", id, Map.of("status", "online"), request);
        return new StatusResponse("online");
    }

    @Transactional
    public StatusResponse offline(Long id, AuthPrincipal principal, HttpServletRequest request) {
        Course target = requireCourse(id);
        if (!"online".equals(target.getStatus())) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "只有已上架课程可以下架");
        }
        LambdaUpdateWrapper<Course> update = new LambdaUpdateWrapper<>();
        update.eq(Course::getId, id)
                .eq(Course::getStatus, "online")
                .set(Course::getStatus, "offline")
                .set(Course::getUpdatedBy, principal.id());
        if (courseMapper.update(null, update) == 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "课程状态已变化，请刷新后重试");
        }
        audit(principal, "offline", id, Map.of("status", "offline"), request);
        return new StatusResponse("offline");
    }

    @Transactional
    public void order(OrderRequest request, AuthPrincipal principal, HttpServletRequest httpRequest) {
        Long stageId = null;
        for (OrderRequest.OrderItem item : request.items()) {
            Course course = requireCourse(item.id());
            if (stageId == null) {
                stageId = course.getStageId();
            } else if (!stageId.equals(course.getStageId())) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                        "只能在同一阶段内调整课程排序");
            }
            courseMapper.update(null, new LambdaUpdateWrapper<Course>()
                    .eq(Course::getId, item.id())
                    .set(Course::getSortOrder, item.sortOrder())
                    .set(Course::getUpdatedBy, principal.id()));
        }
        audit(principal, "update", null,
                Map.of("order_items", request.items().size()), httpRequest);
    }

    private void apply(Course course, Long stageId, NormalizedCourse normalized) {
        course.setStageId(stageId);
        course.setName(normalized.name());
        course.setDescription(normalized.description());
        course.setCoverUrl(normalized.coverUrl());
        course.setCoverFileId(normalized.coverFileId());
        course.setBilibiliUrl(normalized.bilibiliUrl());
        course.setBvid(normalized.bvid());
        course.setDurationSeconds(normalized.durationSeconds());
        course.setVideoCount(normalized.videoCount());
        course.setUpName(normalized.upName());
        course.setDifficulty(normalized.difficulty());
        course.setTagsJson(normalized.tagsJson());
        course.setIsRequired(normalized.isRequired());
        course.setSortOrder(normalized.sortOrder());
    }

    private NormalizedCourse normalize(CourseRequest request) {
        String name = request.name().trim();
        String bilibiliUrl = request.bilibiliUrl().trim();
        if (!bilibiliUrl.startsWith("http://") && !bilibiliUrl.startsWith("https://")) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "B 站链接格式不正确");
        }
        String difficulty = normalizeDifficulty(request.difficulty());
        if (request.durationSeconds() != null && request.durationSeconds() < 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "总时长不能为负数");
        }
        if (request.videoCount() != null && request.videoCount() < 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "P 数不能为负数");
        }
        String tagsJson = normalizeTags(request.tags());
        Long coverFileId = normalizeCoverFileId(request.coverFileId());
        return new NormalizedCourse(
                name,
                trimToNull(request.description()),
                trimToNull(request.coverUrl()),
                coverFileId,
                bilibiliUrl,
                trimToNull(request.bvid()),
                request.durationSeconds(),
                request.videoCount() == null ? 0 : request.videoCount(),
                trimToNull(request.upName()),
                difficulty,
                tagsJson,
                request.isRequired() == null || request.isRequired(),
                request.sortOrder() == null ? 0 : request.sortOrder());
    }

    private Long normalizeCoverFileId(Long coverFileId) {
        if (coverFileId == null) {
            return null;
        }
        FileAsset asset = fileAssetMapper.selectById(coverFileId);
        if (asset == null || !"course_cover".equals(asset.getCategory())) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "课程封面文件不存在");
        }
        return coverFileId;
    }

    private String coverImageUrl(Long coverFileId, String coverUrl) {
        return coverFileId == null ? coverUrl : "/api/v1/course-covers/" + coverFileId;
    }

    private String normalizeTags(JsonNode tags) {
        if (tags == null || tags.isNull()) {
            return null;
        }
        if (!tags.isArray()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "标签格式不正确");
        }
        if (tags.size() > MAX_TAGS) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "标签最多 20 个");
        }
        List<String> values = new ArrayList<>();
        for (JsonNode item : tags) {
            if (!item.isTextual()) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "标签格式不正确");
            }
            String value = item.asText().trim();
            if (value.isEmpty()) {
                continue;
            }
            if (value.length() > MAX_TAG_LENGTH) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "单个标签不能超过 50 字符");
            }
            values.add(value);
        }
        if (values.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(values);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("课程标签序列化失败", ex);
        }
    }

    private String normalizeDifficulty(String difficulty) {
        String value = difficulty == null ? "" : difficulty.trim().toLowerCase(Locale.ROOT);
        if ("基础".equals(value)) {
            value = "basic";
        } else if ("进阶".equals(value)) {
            value = "advanced";
        }
        if (!"basic".equals(value) && !"advanced".equals(value)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "难度只能是基础或进阶");
        }
        return value;
    }

    private String normalizeDifficultyFilter(String difficulty) {
        if (!StringUtils.hasText(difficulty) || "all".equals(difficulty)) {
            return null;
        }
        return normalizeDifficulty(difficulty);
    }

    private Course requireCourse(Long id) {
        Course course = courseMapper.selectById(id);
        if (course == null) {
            throw BusinessException.notFound(ErrorCode.NOT_FOUND, "课程不存在");
        }
        return course;
    }

    private void requireStage(Long stageId) {
        LearningStage stage = stageMapper.selectById(stageId);
        if (stage == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "所属阶段不存在");
        }
    }

    private void assertNameUnique(Long stageId, String name, Long excludeId) {
        Long count = courseMapper.selectCount(new LambdaQueryWrapper<Course>()
                .eq(Course::getStageId, stageId)
                .eq(Course::getName, name)
                .ne(excludeId != null, Course::getId, excludeId));
        if (count != null && count > 0) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "同一阶段下课程名称已存在");
        }
    }

    private String normalizeStatus(String status) {
        if (!StringUtils.hasText(status) || "all".equals(status)) {
            return null;
        }
        if (!STATUSES.contains(status)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "内容状态不合法");
        }
        return status;
    }

    private String normalizeDecision(String decision) {
        if ("approve".equals(decision) || "reject".equals(decision)) {
            return decision;
        }
        throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "审核结果不合法");
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private void assertUpdatedAt(Course target, OffsetDateTime requested) {
        if (target.getUpdatedAt() == null || requested == null) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "缺少更新时间，请刷新后重试");
        }
        Instant actual = target.getUpdatedAt().atZone(TimeUtil.SHANGHAI).toInstant()
                .truncatedTo(ChronoUnit.MILLIS);
        if (!actual.equals(requested.toInstant().truncatedTo(ChronoUnit.MILLIS))) {
            throw BusinessException.conflict(ErrorCode.STATE_CONFLICT, "数据已被修改，请刷新后重试");
        }
    }

    private CourseResponse toResponse(ContentCourseRow row) {
        return new CourseResponse(
                String.valueOf(row.getId()), String.valueOf(row.getStageId()), row.getStageName(),
                String.valueOf(row.getDirectionId()), row.getDirectionName(),
                row.getName(), row.getDescription(), row.getCoverUrl(),
                toId(row.getCoverFileId()),
                coverImageUrl(row.getCoverFileId(), row.getCoverUrl()),
                row.getBilibiliUrl(),
                row.getBvid(), row.getDurationSeconds(),
                row.getVideoCount() == null ? 0 : row.getVideoCount(), row.getUpName(),
                row.getDifficulty(), readTags(row.getTags()),
                row.getIsRequired() != null && row.getIsRequired(),
                row.getIsRecommended() != null && row.getIsRecommended(),
                row.getSortOrder() == null ? 0 : row.getSortOrder(), row.getStatus(),
                toId(row.getCreatedBy()), toId(row.getUpdatedBy()), toId(row.getReviewedBy()),
                TimeUtil.toOffset(row.getReviewedAt()), row.getRejectReason(),
                TimeUtil.toOffset(row.getCreatedAt()), TimeUtil.toOffset(row.getUpdatedAt()));
    }

    private JsonNode readTags(String tagsJson) {
        if (!StringUtils.hasText(tagsJson)) {
            return null;
        }
        try {
            return objectMapper.readTree(tagsJson);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    private String toId(Long id) {
        return id == null ? null : String.valueOf(id);
    }

    private void audit(AuthPrincipal principal, String action, Long objectId,
                       Map<String, Object> detail, HttpServletRequest request) {
        String detailJson = null;
        try {
            detailJson = objectMapper.writeValueAsString(detail);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize course audit detail, action={}", action);
        }
        auditLogService.record(principal.id(), action, "course",
                objectId == null ? null : String.valueOf(objectId), detailJson, request);
    }

    private record NormalizedCourse(
            String name,
            String description,
            String coverUrl,
            Long coverFileId,
            String bilibiliUrl,
            String bvid,
            Integer durationSeconds,
            int videoCount,
            String upName,
            String difficulty,
            String tagsJson,
            boolean isRequired,
            int sortOrder
    ) {
    }

    private record PageWindow(int page, int pageSize, int offset) {

        static PageWindow of(int page, int pageSize) {
            int normalizedPage = page <= 0 ? 1 : page;
            int normalizedSize = pageSize <= 0
                    ? DEFAULT_PAGE_SIZE
                    : Math.min(pageSize, MAX_PAGE_SIZE);
            return new PageWindow(normalizedPage, normalizedSize,
                    (normalizedPage - 1) * normalizedSize);
        }
    }
}