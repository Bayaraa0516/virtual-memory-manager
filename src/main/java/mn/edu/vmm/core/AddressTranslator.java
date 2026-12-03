package mn.edu.vmm.core;

import java.util.ArrayList;
import java.util.List;

public class AddressTranslator {

    public static final int PAGE_SIZE = 256;
    public static final int PAGE_NUMBER_BITS = 8;
    public static final int OFFSET_BITS = 8;

    public static final int MAX_LOGICAL_ADDRESS = 65535;
    public static final int NUMBER_OF_PAGES = 256;

    private static final int OFFSET_MASK = PAGE_SIZE - 1;   // 0xFF
    private static final int MAX_PAGE = NUMBER_OF_PAGES - 1; // 255

    public int extractPageNumber(int logicalAddress) {

        validateLogicalAddress(logicalAddress);

        return (logicalAddress >> OFFSET_BITS) & OFFSET_MASK;
    }

    public int extractOffset(int logicalAddress) {

        validateLogicalAddress(logicalAddress);

        return logicalAddress & OFFSET_MASK;
    }

    public int createPhysicalAddress(
            int frameNumber,
            int offset) {

        if (frameNumber < 0 || frameNumber > MAX_PAGE) {
            throw new IllegalArgumentException(
                    "Frame number must be between 0 and 255.");
        }

        if (offset < 0 || offset > OFFSET_MASK) {
            throw new IllegalArgumentException(
                    "Offset must be between 0 and 255.");
        }

        return (frameNumber << OFFSET_BITS) | offset;
    }

    public void validateLogicalAddress(int logicalAddress) {

        if (logicalAddress < 0 ||
                logicalAddress > MAX_LOGICAL_ADDRESS) {

            throw new IllegalArgumentException(
                    "Logical address must be between 0 and 65535.");
        }
    }

    /**
     * Parses one Reference String value as a logical address.
     * Accepts decimal ("1025") or hex ("0x401"). The error message names
     * the bad value so the user knows what to fix (report B1).
     */
    public int parseLogicalAddress(String token) {

        String t = token == null ? "" : token.trim();

        if (t.isEmpty()) {
            throw new IllegalArgumentException(
                    "Reference String contains an empty value.");
        }

        long value;
        try {
            if (t.startsWith("0x") || t.startsWith("0X")) {
                value = Long.parseLong(t.substring(2), 16);
            } else {
                value = Long.parseLong(t);
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Reference String: '" + t + "' is not a valid number.");
        }

        if (value < 0 || value > MAX_LOGICAL_ADDRESS) {
            throw new IllegalArgumentException(
                    "Reference String: '" + t
                    + "' must be between 0 and 65535.");
        }

        return (int) value;
    }

    /**
     * Converts the Reference String text into logical addresses.
     *
     * addressMode = true  : every value is a logical address (0-65535),
     *                       so the offset is really used (report A5).
     * addressMode = false : every value is a page number (0-255), offset 0.
     *                       Keeps the Manual's tests (1,2,3,4,... = 10/8/6 faults).
     */
    public List<Integer> parseReferenceString(String text,
                                              boolean addressMode) {

        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Reference String cannot be empty.");
        }

        List<Integer> addresses = new ArrayList<>();

        for (String token : text.split(",")) {

            int value = parseLogicalAddress(token);

            if (addressMode) {
                addresses.add(value);
            } else {
                if (value > MAX_PAGE) {
                    throw new IllegalArgumentException(
                            "Page numbers must be between 0 and 255: '"
                            + token.trim() + "'");
                }
                addresses.add(value << OFFSET_BITS);
            }
        }

        return addresses;
    }
}
