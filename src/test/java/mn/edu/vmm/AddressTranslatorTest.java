package mn.edu.vmm;

import mn.edu.vmm.core.AddressTranslator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AddressTranslatorTest {

    private AddressTranslator translator;

    @BeforeEach
    void setUp() {
        translator = new AddressTranslator();
    }

    @Test
    void shouldExtractPageNumber() {
        assertEquals(4, translator.extractPageNumber(1025));
    }

    @Test
    void shouldExtractOffset() {
        assertEquals(1, translator.extractOffset(1025));
    }

    @Test
    void shouldCreatePhysicalAddress() {
        assertEquals(513, translator.createPhysicalAddress(2, 1));
    }

    @Test
    void shouldHandleMaximumLogicalAddress() {
        assertEquals(255, translator.extractPageNumber(65535));
        assertEquals(255, translator.extractOffset(65535));
    }

    @Test
    void shouldRejectNegativeLogicalAddress() {
        assertThrows(IllegalArgumentException.class,
                () -> translator.extractPageNumber(-1));
    }

    @Test
    void shouldRejectAddressGreaterThan65535() {
        assertThrows(IllegalArgumentException.class,
                () -> translator.extractOffset(65536));
    }

    // ---- new tests (report A5, A6, B1) ----

    @Test
    void shouldHandlePageBoundary() {
        assertEquals(0, translator.extractPageNumber(255));
        assertEquals(255, translator.extractOffset(255));
        assertEquals(1, translator.extractPageNumber(256));
        assertEquals(0, translator.extractOffset(256));
    }

    @Test
    void shouldHandleTextbookExample() {          // 19986 = 0x4E12
        assertEquals(78, translator.extractPageNumber(19986));
        assertEquals(18, translator.extractOffset(19986));
    }

    @Test
    void shouldRoundTripAddress() {
        for (int a : new int[]{0, 1, 255, 256, 1025, 19986, 65535}) {
            int page = translator.extractPageNumber(a);
            int offset = translator.extractOffset(a);
            assertEquals(a, (page << 8) | offset);
        }
    }

    @Test
    void shouldRejectBadPhysicalAddressInputs() {
        assertThrows(IllegalArgumentException.class,
                () -> translator.createPhysicalAddress(1, 256));
        assertThrows(IllegalArgumentException.class,
                () -> translator.createPhysicalAddress(-1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> translator.createPhysicalAddress(256, 0));
    }

    @Test
    void shouldParseDecimalAndHex() {
        assertEquals(1025, translator.parseLogicalAddress(" 1025 "));
        assertEquals(0x1A4B, translator.parseLogicalAddress("0x1A4B"));
        assertEquals(10, translator.parseLogicalAddress("010")); // decimal, not octal
    }

    @Test
    void shouldNameBadValueInErrorMessage() {     // B1
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> translator.parseReferenceString("1,a,3", true));
        assertTrue(e.getMessage().contains("'a'"));
        assertFalse(e.getMessage().toLowerCase().contains("frame"));
    }

    @Test
    void shouldRejectEmptyAndOutOfRangeReferenceString() {
        assertThrows(IllegalArgumentException.class,
                () -> translator.parseReferenceString("  ", true));
        assertThrows(IllegalArgumentException.class,
                () -> translator.parseReferenceString("-1,2", true));
        assertThrows(IllegalArgumentException.class,
                () -> translator.parseReferenceString("70000", true));
    }

    @Test
    void addressModeShouldKeepOffset() {          // A5: offset no longer always 0
        assertEquals(List.of(1025, 2),
                translator.parseReferenceString("1025,2", true));
    }

    @Test
    void pageModeShouldMultiplyBy256() {          // Manual's tests keep working
        assertEquals(List.of(256, 512, 768),
                translator.parseReferenceString("1,2,3", false));
        assertThrows(IllegalArgumentException.class,
                () -> translator.parseReferenceString("256", false));
    }
}
