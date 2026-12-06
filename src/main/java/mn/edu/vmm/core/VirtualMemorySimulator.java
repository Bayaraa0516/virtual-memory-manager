package mn.edu.vmm.core;

import mn.edu.vmm.model.PhysicalMemory;
import mn.edu.vmm.algorithm.PageReplacementAlgorithm;
import mn.edu.vmm.model.Page;
import mn.edu.vmm.model.PageTable;
import mn.edu.vmm.model.SimulationResult;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class VirtualMemorySimulator {

    private final PhysicalMemory physicalMemory;
    private final PageTable pageTable;
    private final TLB tlb;
    private final BackingStore backingStore;
    private final PageReplacementAlgorithm algorithm;
    private final AddressTranslator addressTranslator;

    private int pageFaultCount;
    private int pageHitCount;
    private int tlbHitCount;
    private int totalReferences;

    private List<Integer> referenceString;

    public VirtualMemorySimulator(
            int frameCount,
            BackingStore backingStore,
            PageReplacementAlgorithm algorithm) {

        this.physicalMemory =
                new PhysicalMemory(frameCount);

        this.pageTable =
                new PageTable();

        this.tlb =
                new TLB();

        this.backingStore =
                backingStore;

        this.algorithm =
                algorithm;

        this.addressTranslator =
                new AddressTranslator();

        this.referenceString =
                new ArrayList<>();

        pageFaultCount = 0;
        pageHitCount = 0;
        tlbHitCount = 0;
        totalReferences = 0;
    }

    // =========================================
    // MEMORY ACCESS
    // =========================================

    public SimulationResult accessMemory(
            int logicalAddress) throws IOException {

        addressTranslator.validateLogicalAddress(
                logicalAddress
        );

        int pageNumber =
                addressTranslator.extractPageNumber(
                        logicalAddress
                );

        int offset =
                addressTranslator.extractOffset(
                        logicalAddress
                );

        // Энэ хандалтын reference string дахь байрлал
        int currentIndex = totalReferences;

        Integer frameNumber =
                tlb.lookup(pageNumber);

        boolean tlbHit =
                frameNumber != null;

        boolean pageFault = false;

        int victimPageNumber = -1;
        int victimFrameNumber = -1;

        // =====================================
        // TLB MISS
        // =====================================

        if (frameNumber == null) {

            frameNumber =
                    pageTable.getFrameNumber(
                            pageNumber
                    );

            // =================================
            // PAGE FAULT
            // =================================

            if (frameNumber == null) {

                pageFault = true;

                int[] replacementInfo = {
                        -1, -1
                };

                frameNumber =
                        handlePageFault(
                                pageNumber,
                                currentIndex,
                                replacementInfo
                        );

                victimPageNumber =
                        replacementInfo[0];

                victimFrameNumber =
                        replacementInfo[1];
            }

            // =================================
            // PAGE HIT (TLB MISS)
            // =================================

            else {

                tlb.addEntry(
                        pageNumber,
                        frameNumber
                );
            }
        }

        // Хандалт амжилттай болсны дараа л тоолуурыг нэмнэ
        totalReferences++;

        if (pageFault) {
            pageFaultCount++;
        } else {
            pageHitCount++;
        }

        if (tlbHit) {
            tlbHitCount++;
        }

        algorithm.pageAccessed(
                pageNumber
        );

        // =====================================
        // ADDRESS TRANSLATION
        // =====================================

        int physicalAddress =
                addressTranslator.createPhysicalAddress(
                        frameNumber,
                        offset
                );

        byte value =
                physicalMemory.readByte(
                        frameNumber,
                        offset
                );

        return new SimulationResult(
                logicalAddress,
                pageNumber,
                offset,
                frameNumber,
                physicalAddress,
                value,
                pageFault,
                !pageFault,
                tlbHit,
                victimPageNumber,
                victimFrameNumber,
                victimPageNumber != -1
        );
    }

    // =========================================
    // HANDLE PAGE FAULT
    // =========================================

    private int handlePageFault(
            int pageNumber,
            int currentIndex,
            int[] replacementInfo) throws IOException {

        // Эхлээд Backing Store-оос уншина.
        // Уншиж чадахгүй бол санах ойн төлөв өөрчлөгдөхгүй.
        byte[] pageData =
                backingStore.readPage(
                        pageNumber
                );

        int frameNumber =
                physicalMemory.findFreeFrame();

        // =====================================
        // PAGE REPLACEMENT
        // =====================================

        if (frameNumber == -1) {

            List<Integer> loadedPages =
                    new ArrayList<>(
                            pageTable.getMappings()
                                    .keySet()
                    );

            int victimPage =
                    algorithm.selectVictimPage(
                            loadedPages,
                            referenceString,
                            currentIndex
                    );

            int victimFrame =
                    pageTable.getFrameNumber(
                            victimPage
                    );

            replacementInfo[0] =
                    victimPage;

            replacementInfo[1] =
                    victimFrame;

            pageTable.removePage(
                    victimPage
            );

            tlb.invalidate(
                    victimPage
            );

            algorithm.pageRemoved(
                    victimPage
            );

            physicalMemory.removePage(
                    victimFrame
            );

            frameNumber =
                    victimFrame;
        }

        // =====================================
        // LOAD NEW PAGE
        // =====================================

        physicalMemory.loadPage(
                frameNumber,
                new Page(pageNumber),
                pageData
        );

        pageTable.mapPage(
                pageNumber,
                frameNumber
        );

        tlb.addEntry(
                pageNumber,
                frameNumber
        );

        algorithm.pageLoaded(
                pageNumber
        );

        return frameNumber;
    }

    // =========================================
    // REFERENCE STRING
    // =========================================

    public void setReferenceString(
            List<Integer> referenceString) {

        this.referenceString =
                new ArrayList<>(
                        referenceString
                );
    }

    // =========================================
    // RESET
    // =========================================

    public void reset() {

        physicalMemory.clear();

        pageTable.clear();

        tlb.clear();

        algorithm.reset();

        pageFaultCount = 0;

        pageHitCount = 0;

        tlbHitCount = 0;

        totalReferences = 0;
    }

    // =========================================
    // STATISTICS GETTERS
    // =========================================

    public int getPageFaultCount() {
        return pageFaultCount;
    }

    public int getPageHitCount() {
        return pageHitCount;
    }

    public int getTotalReferences() {
        return totalReferences;
    }

    public double getPageFaultRate() {

        if (totalReferences == 0) {
            return 0.0;
        }

        return (double) pageFaultCount
                / totalReferences;
    }

    public int getTlbHitCount() {
        return tlbHitCount;
    }

    public double getTlbHitRate() {

        if (totalReferences == 0) {
            return 0.0;
        }

        return (double) tlbHitCount
                / totalReferences;
    }

    public List<Integer> getReferenceString() {
        return List.copyOf(referenceString);
    }

    // =========================================
    // COMPONENT GETTERS
    // =========================================

    public PhysicalMemory getPhysicalMemory() {
        return physicalMemory;
    }

    public PageTable getPageTable() {
        return pageTable;
    }

    public TLB getTLB() {
        return tlb;
    }

    public PageReplacementAlgorithm getAlgorithm() {
        return algorithm;
    }
}
