package mn.edu.vmm.algorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class OptimalAlgorithm implements PageReplacementAlgorithm {

    // Page-ууд санах ойд орсон дараалал.
    // Хэд хэдэн Page цааш ашиглагдахгүй бол хамгийн эрт орсныг нь сонгоно.
    private final List<Integer> loadOrder;

    public OptimalAlgorithm() {
        loadOrder = new ArrayList<>();
    }

    @Override
    public int selectVictimPage(
            List<Integer> loadedPages,
            List<Integer> referenceString,
            int currentIndex
    ) {

        if (loadedPages.isEmpty()) {
            throw new IllegalStateException(
                    "No pages available for replacement."
            );
        }

        List<Integer> candidates = new ArrayList<>(loadedPages);
        candidates.sort(Comparator.comparingInt(this::loadPosition));

        int victimPage = -1;
        int farthestDistance = -1;

        for (int page : candidates) {

            int nextUse = findNextUse(
                    page,
                    referenceString,
                    currentIndex
            );

            // Цааш дахин ашиглагдахгүй Page.
            if (nextUse == -1) {
                return page;
            }

            if (nextUse > farthestDistance) {
                farthestDistance = nextUse;
                victimPage = page;
            }
        }

        return victimPage;
    }

    // currentIndex-ээс хойшхи хамгийн ойрын хэрэглээ, байхгүй бол -1
    public static int findNextUse(
            int page,
            List<Integer> referenceString,
            int currentIndex
    ) {

        for (int i = currentIndex + 1;
             i < referenceString.size();
             i++) {

            if (referenceString.get(i) == page) {
                return i;
            }
        }

        return -1;
    }

    private int loadPosition(int page) {
        int index = loadOrder.indexOf(page);
        return index == -1 ? Integer.MAX_VALUE : index;
    }

    @Override
    public void pageLoaded(int pageNumber) {
        loadOrder.remove(Integer.valueOf(pageNumber));
        loadOrder.add(pageNumber);
    }

    @Override
    public void pageRemoved(int pageNumber) {
        loadOrder.remove(Integer.valueOf(pageNumber));
    }

    @Override
    public void pageAccessed(int pageNumber) {
    }

    @Override
    public void reset() {
        loadOrder.clear();
    }

    @Override
    public String getName() {
        return "Optimal";
    }
}
