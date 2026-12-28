package cn.we.grant.common.enums;

import cn.we.grant.common.exception.BizException;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AuditStatusTest {

    /** 需求白名单的独立声明，用来交叉验证 canTransitionTo，避免实现与断言同源 */
    private static final Map<AuditStatus, Set<AuditStatus>> EXPECTED = new EnumMap<>(AuditStatus.class);

    static {
        EXPECTED.put(AuditStatus.DRAFT, EnumSet.of(AuditStatus.PENDING));
        EXPECTED.put(AuditStatus.PENDING, EnumSet.of(AuditStatus.DEPT_PASS, AuditStatus.DEPT_REJECT));
        EXPECTED.put(AuditStatus.DEPT_PASS, EnumSet.of(AuditStatus.FINAL_PASS, AuditStatus.FINAL_REJECT, AuditStatus.RETURNED));
        EXPECTED.put(AuditStatus.DEPT_REJECT, EnumSet.of(AuditStatus.PENDING));
        EXPECTED.put(AuditStatus.FINAL_REJECT, EnumSet.of(AuditStatus.PENDING));
        EXPECTED.put(AuditStatus.RETURNED, EnumSet.of(AuditStatus.PENDING));
        EXPECTED.put(AuditStatus.FINAL_PASS, EnumSet.noneOf(AuditStatus.class));
    }

    @Test
    void allTransitionsMatchWhitelist() {
        for (AuditStatus from : AuditStatus.values()) {
            for (AuditStatus to : AuditStatus.values()) {
                assertEquals(EXPECTED.get(from).contains(to), from.canTransitionTo(to),
                        "流转 " + from + " -> " + to + " 不符合白名单");
            }
        }
    }

    @Test
    void draftCannotJumpToFinalPass() {
        assertFalse(AuditStatus.DRAFT.canTransitionTo(AuditStatus.FINAL_PASS));
        assertFalse(AuditStatus.DRAFT.canTransitionTo(AuditStatus.DEPT_PASS));
        assertTrue(AuditStatus.DRAFT.canTransitionTo(AuditStatus.PENDING));
    }

    @Test
    void finalPassIsTerminal() {
        assertTrue(AuditStatus.FINAL_PASS.isTerminal());
        for (AuditStatus to : AuditStatus.values()) {
            assertFalse(AuditStatus.FINAL_PASS.canTransitionTo(to));
        }
    }

    @Test
    void editableStatusesMatchRequirement() {
        assertTrue(AuditStatus.DRAFT.isEditable());
        assertTrue(AuditStatus.DEPT_REJECT.isEditable());
        assertTrue(AuditStatus.FINAL_REJECT.isEditable());
        assertTrue(AuditStatus.RETURNED.isEditable());
        assertFalse(AuditStatus.PENDING.isEditable());
        assertFalse(AuditStatus.DEPT_PASS.isEditable());
        assertFalse(AuditStatus.FINAL_PASS.isEditable());
    }

    @Test
    void ofCodeMapsAndRejectsUnknown() {
        assertEquals(AuditStatus.DEPT_PASS, AuditStatus.of(11));
        assertEquals(AuditStatus.DRAFT, AuditStatus.of(-1));
        BizException ex = assertThrows(BizException.class, () -> AuditStatus.of(99));
        assertEquals(40000, ex.getCode());
        assertFalse(AuditStatus.PENDING.canTransitionTo(null));
    }
}
