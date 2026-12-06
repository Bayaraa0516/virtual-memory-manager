package mn.edu.vmm;

import mn.edu.vmm.algorithm.FIFOAlgorithm;
import mn.edu.vmm.algorithm.LRUAlgorithm;
import mn.edu.vmm.algorithm.OptimalAlgorithm;
import mn.edu.vmm.algorithm.PageReplacementAlgorithm;
import mn.edu.vmm.core.BackingStore;
import mn.edu.vmm.core.VirtualMemorySimulator;
import mn.edu.vmm.model.SimulationResult;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PageReplacementTest {

    private static final List<Integer> BASE =
            List.of(1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5);

    static PageReplacementAlgorithm algorithm(String name) {
        return switch (name) {
            case "FIFO" -> new FIFOAlgorithm();
            case "LRU" -> new LRUAlgorithm();
            default -> new OptimalAlgorithm();
        };
    }

    static VirtualMemorySimulator run(String name,
                                      int frames,
                                      List<Integer> pages,
                                      List<Integer> victims)
            throws IOException {

        VirtualMemorySimulator simulator = new VirtualMemorySimulator(
                frames,
                new BackingStore("BACKING_STORE.bin"),
                algorithm(name)
        );

        simulator.setReferenceString(pages);

        for (int page : pages) {
            SimulationResult result = simulator.accessMemory(page * 256);

            if (victims != null && result.isPageReplacement()) {
                victims.add(result.getVictimPageNumber());
            }
        }

        return simulator;
    }

    // Сурах бичгийн тодорхойлолтоор гараар бодсон утгууд
    @ParameterizedTest(name = "{0}, frames={1} -> {2} faults")
    @CsvSource({
            "FIFO, 1, 12", "LRU, 1, 12", "OPT, 1, 12",
            "FIFO, 2, 12", "LRU, 2, 12", "OPT, 2, 9",
            "FIFO, 3, 9",  "LRU, 3, 10", "OPT, 3, 7",
            "FIFO, 4, 10", "LRU, 4, 8",  "OPT, 4, 6"
    })
    void faultCountsMatchTextbook(String name, int frames, int faults)
            throws IOException {

        VirtualMemorySimulator simulator = run(name, frames, BASE, null);

        assertEquals(12, simulator.getTotalReferences());
        assertEquals(faults, simulator.getPageFaultCount());
        assertEquals(12 - faults, simulator.getPageHitCount());
    }

    @Test
    void fifoShowsBeladysAnomaly() throws IOException {

        int threeFrames = run("FIFO", 3, BASE, null).getPageFaultCount();
        int fourFrames = run("FIFO", 4, BASE, null).getPageFaultCount();

        assertTrue(fourFrames > threeFrames);
    }

    @Test
    void victimOrderIsCorrect() throws IOException {

        List<Integer> fifo = new ArrayList<>();
        List<Integer> lru = new ArrayList<>();
        List<Integer> opt = new ArrayList<>();

        run("FIFO", 4, BASE, fifo);
        run("LRU", 4, BASE, lru);
        run("OPT", 4, BASE, opt);

        assertEquals(List.of(1, 2, 3, 4, 5, 1), fifo);
        assertEquals(List.of(3, 4, 5, 1), lru);
        assertEquals(List.of(4, 1), opt);
    }

    @Test
    void optIsDeterministic() throws IOException {

        List<Integer> first = new ArrayList<>();
        run("OPT", 4, BASE, first);

        for (int i = 0; i < 20; i++) {
            List<Integer> again = new ArrayList<>();
            run("OPT", 4, BASE, again);
            assertEquals(first, again);
        }
    }

    @Test
    void optNeverWorseThanFifoOrLru() throws IOException {

        java.util.Random random = new java.util.Random(42);

        for (int test = 0; test < 300; test++) {

            List<Integer> pages = new ArrayList<>();
            int length = 5 + random.nextInt(60);
            int pageRange = 2 + random.nextInt(20);

            for (int i = 0; i < length; i++) {
                pages.add(random.nextInt(pageRange));
            }

            int frames = 1 + random.nextInt(8);

            int opt = run("OPT", frames, pages, null).getPageFaultCount();
            int fifo = run("FIFO", frames, pages, null).getPageFaultCount();
            int lru = run("LRU", frames, pages, null).getPageFaultCount();

            assertTrue(opt <= fifo, "OPT > FIFO for " + pages);
            assertTrue(opt <= lru, "OPT > LRU for " + pages);
        }
    }
}
