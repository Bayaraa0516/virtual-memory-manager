package mn.edu.vmm;

import mn.edu.vmm.algorithm.FIFOAlgorithm;
import mn.edu.vmm.core.BackingStore;
import mn.edu.vmm.core.TLB;
import mn.edu.vmm.core.VirtualMemorySimulator;
import mn.edu.vmm.model.SimulationResult;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VirtualMemorySimulatorTest {

    private VirtualMemorySimulator simulator(int frames) {
        return new VirtualMemorySimulator(
                frames,
                new BackingStore("BACKING_STORE.bin"),
                new FIFOAlgorithm()
        );
    }

    @Test
    void firstAccessIsFaultSecondIsTlbHit() throws IOException {

        VirtualMemorySimulator simulator = simulator(4);

        SimulationResult first = simulator.accessMemory(5 * 256);
        SimulationResult second = simulator.accessMemory(5 * 256);

        assertTrue(first.isPageFault());
        assertFalse(first.isTlbHit());
        assertTrue(second.isPageHit());
        assertTrue(second.isTlbHit());
        assertEquals(1, simulator.getTlbHitCount());
    }

    @Test
    void tlbEvictionFallsBackToPageTable() throws IOException {

        VirtualMemorySimulator simulator = simulator(20);

        // 17 өөр page: TLB (16) дүүрч page 0 гарна
        for (int page = 0; page <= 16; page++) {
            simulator.accessMemory(page * 256);
        }

        SimulationResult result = simulator.accessMemory(0);

        assertTrue(result.isPageHit());
        assertFalse(result.isTlbHit());
        assertEquals(18, simulator.getTotalReferences());
        assertEquals(17, simulator.getPageFaultCount());
        assertEquals(0, simulator.getTlbHitCount());
        assertEquals(16, simulator.getTLB().getSize());
    }

    @Test
    void victimIsRemovedFromTlbAndPageTable() throws IOException {

        VirtualMemorySimulator simulator = simulator(1);

        simulator.accessMemory(1 * 256);
        SimulationResult result = simulator.accessMemory(2 * 256);

        assertTrue(result.isPageReplacement());
        assertEquals(1, result.getVictimPageNumber());
        assertFalse(simulator.getPageTable().isPageLoaded(1));
        assertNull(simulator.getTLB().getEntries().get(1));
    }

    @Test
    void addressModeUsesOffsetAndReadsBackingStore() throws IOException {

        VirtualMemorySimulator simulator = simulator(4);

        SimulationResult result = simulator.accessMemory(1025);

        assertEquals(4, result.getPageNumber());
        assertEquals(1, result.getOffset());
        assertEquals(1, result.getPhysicalAddress());   // frame 0, offset 1

        try (RandomAccessFile file =
                     new RandomAccessFile("BACKING_STORE.bin", "r")) {
            file.seek(1025);
            assertEquals(file.readByte(), result.getValue());
        }
    }

    @Test
    void ratesAreCalculated() throws IOException {

        VirtualMemorySimulator simulator = simulator(4);
        simulator.setReferenceString(List.of(1, 2, 1, 1));

        for (int page : List.of(1, 2, 1, 1)) {
            simulator.accessMemory(page * 256);
        }

        assertEquals(0.5, simulator.getPageFaultRate(), 1e-9);
        assertEquals(0.5, simulator.getTlbHitRate(), 1e-9);
    }

    @Test
    void missingBackingStoreDoesNotChangeCounters() {

        VirtualMemorySimulator simulator = new VirtualMemorySimulator(
                4,
                new BackingStore("does_not_exist.bin"),
                new FIFOAlgorithm()
        );

        assertThrows(IOException.class,
                () -> simulator.accessMemory(256));

        assertEquals(0, simulator.getTotalReferences());
        assertEquals(0, simulator.getPageFaultCount());
        assertEquals(0, simulator.getPageTable().size());
    }

    @Test
    void resetClearsEverything() throws IOException {

        VirtualMemorySimulator simulator = simulator(2);

        for (int page : List.of(1, 2, 3, 1)) {
            simulator.accessMemory(page * 256);
        }

        simulator.reset();

        assertEquals(0, simulator.getTotalReferences());
        assertEquals(0, simulator.getPageFaultCount());
        assertEquals(0, simulator.getPageHitCount());
        assertEquals(0, simulator.getTlbHitCount());
        assertEquals(0, simulator.getPageTable().size());
        assertEquals(0, simulator.getTLB().getSize());
        assertTrue(simulator.getPhysicalMemory().hasFreeFrame());
    }

    @Test
    void pageTableMappingsAreSortedByPage() throws IOException {

        VirtualMemorySimulator simulator = simulator(4);

        for (int page : List.of(9, 3, 7, 1)) {
            simulator.accessMemory(page * 256);
        }

        assertEquals(List.of(1, 3, 7, 9),
                new ArrayList<>(simulator.getPageTable().getMappings().keySet()));
    }

    @Test
    void tlbKeepsInsertionOrder() {

        TLB tlb = new TLB();
        tlb.addEntry(5, 0);
        tlb.addEntry(2, 1);
        tlb.addEntry(9, 2);

        assertEquals(List.of(5, 2, 9),
                new ArrayList<>(tlb.getEntries().keySet()));
    }
}
