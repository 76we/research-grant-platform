package cn.we.grant.common.audit;

import cn.we.grant.common.auth.SessionInfo;
import cn.we.grant.common.entity.BaseAuditEntity;
import cn.we.grant.common.entity.RmsAuditRecord;
import cn.we.grant.common.entity.RmsProject;
import cn.we.grant.common.enums.AuditAction;
import cn.we.grant.common.enums.BizType;
import cn.we.grant.common.exception.BizException;
import cn.we.grant.common.mapper.RmsAuditRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class AuditBizTest {

    private AuditHandler handler;
    private RmsAuditRecordMapper recordMapper;
    private AuditBiz auditBiz;
    private SessionInfo deptSession;

    @BeforeEach
    void setUp() {
        handler = mock(AuditHandler.class);
        recordMapper = mock(RmsAuditRecordMapper.class);
        when(handler.type()).thenReturn(BizType.PROJECT);
        auditBiz = new AuditBiz(List.of(handler), recordMapper);
        deptSession = new SessionInfo(9001L, 3001L, 1002L, "dept_secretary", Set.of(), List.of());
    }

    private RmsProject project(int status, int version) {
        RmsProject p = new RmsProject();
        p.setId(100L);
        p.setAuditStatus(status);
        p.setVersion(version);
        p.setOwnerId(2001L);
        p.setDeptId(3001L);
        return p;
    }

    @Test
    void legalTransitionUpdatesStatusAndInsertsReadonlyRecord() {
        when(handler.getById(100L)).thenReturn(project(1, 0));
        when(handler.updateWithVersion(any(BaseAuditEntity.class))).thenReturn(1);

        auditBiz.decide(new AuditDecideCmd(BizType.PROJECT, 100L, AuditAction.DEPT_PASS, "同意"), deptSession);

        ArgumentCaptor<BaseAuditEntity> entityCaptor = ArgumentCaptor.forClass(BaseAuditEntity.class);
        verify(handler).updateWithVersion(entityCaptor.capture());
        assertEquals(11, entityCaptor.getValue().getAuditStatus());
        assertNotNull(entityCaptor.getValue().getAuditTime());

        ArgumentCaptor<RmsAuditRecord> recordCaptor = ArgumentCaptor.forClass(RmsAuditRecord.class);
        verify(recordMapper).insert(recordCaptor.capture());
        RmsAuditRecord record = recordCaptor.getValue();
        assertEquals("PROJECT", record.getBizType());
        assertEquals(1, record.getFromStatus());
        assertEquals(11, record.getToStatus());
        assertEquals("DEPT_PASS", record.getAction());
        assertEquals(9001L, record.getOperatorId());
    }

    @Test
    void illegalTransitionRejectsWithoutUpdateOrRecord() {
        when(handler.getById(100L)).thenReturn(project(-1, 0));

        BizException ex = assertThrows(BizException.class, () ->
                auditBiz.decide(new AuditDecideCmd(BizType.PROJECT, 100L, AuditAction.DEPT_PASS, ""), deptSession));

        assertEquals(40901, ex.getCode());
        verify(handler, never()).updateWithVersion(any());
        verify(recordMapper, never()).insert(any(RmsAuditRecord.class));
    }

    @Test
    void roleMismatchRejectsBeforeQuery() {
        SessionInfo researcher = new SessionInfo(2001L, 3001L, 1001L, "researcher", Set.of(), List.of());

        BizException ex = assertThrows(BizException.class, () ->
                auditBiz.decide(new AuditDecideCmd(BizType.PROJECT, 100L, AuditAction.DEPT_PASS, ""), researcher));

        assertEquals(40300, ex.getCode());
        verify(handler, never()).getById(anyLong());
    }

    @Test
    void optimisticLockConflictThrowsAndRollsBackRecord() {
        when(handler.getById(100L)).thenReturn(project(1, 0));
        when(handler.updateWithVersion(any(BaseAuditEntity.class))).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () ->
                auditBiz.decide(new AuditDecideCmd(BizType.PROJECT, 100L, AuditAction.DEPT_PASS, ""), deptSession));

        assertEquals(40900, ex.getCode());
        verify(recordMapper, never()).insert(any(RmsAuditRecord.class));
    }

    @Test
    void twoConcurrentDecisionsOnlyOneSucceeds() throws InterruptedException {
        AtomicInteger dbVersion = new AtomicInteger(0);
        AtomicReference<Integer> dbStatus = new AtomicReference<>(1);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        Set<Integer> rejectCodes = ConcurrentHashMap.newKeySet();

        when(handler.getById(anyLong())).thenAnswer(inv -> project(dbStatus.get(), dbVersion.get()));
        // 模拟数据库 UPDATE ... WHERE id = ? AND version = ? 的原子性
        when(handler.updateWithVersion(any(BaseAuditEntity.class))).thenAnswer(inv -> {
            BaseAuditEntity e = inv.getArgument(0);
            if (dbVersion.compareAndSet(e.getVersion(), e.getVersion() + 1)) {
                dbStatus.set(e.getAuditStatus());
                return 1;
            }
            return 0;
        });

        CountDownLatch start = new CountDownLatch(1);
        Runnable task = () -> {
            try {
                start.await();
                auditBiz.decide(new AuditDecideCmd(BizType.PROJECT, 100L, AuditAction.DEPT_PASS, "通过"), deptSession);
                success.incrementAndGet();
            } catch (InterruptedException ignored) {
            } catch (BizException ex) {
                rejected.incrementAndGet();
                rejectCodes.add(ex.getCode());
            }
        };
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);
        t1.start();
        t2.start();
        start.countDown();
        t1.join();
        t2.join();

        // 两条并发审核恰好一条成功；另一条可能撞乐观锁 40900，
        // 也可能在 getById 时已读到更新后的状态而撞状态机 40901 —— 两者都是正确的并发拒绝
        assertEquals(1, success.get());
        assertEquals(1, rejected.get());
        assertTrue(Set.of(40900, 40901).containsAll(rejectCodes), "拒绝码应来自并发冲突或非法流转：" + rejectCodes);
        assertEquals(11, dbStatus.get());
        verify(recordMapper, times(1)).insert(any(RmsAuditRecord.class));
    }
}
