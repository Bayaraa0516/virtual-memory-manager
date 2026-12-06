# Test cases

Run the program (`mvn javafx:run`), enter the values below and press **Start Simulation**.
Expected values are calculated by hand from the textbook definitions and are also
checked automatically by `mvn test` (`PageReplacementTest`, `VirtualMemorySimulatorTest`).

## 1. Main test (Input Mode = Page Numbers)

Reference String: `1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5` (12 accesses)

| Frames | FIFO faults | LRU faults | OPT faults |
|-------:|------------:|-----------:|-----------:|
| 1 | 12 | 12 | 12 |
| 2 | 12 | 12 | 9 |
| 3 | 9  | 10 | 7 |
| 4 | 10 | 8  | 6 |

Page Hits = 12 - Page Faults. With 4 frames TLB Hits = Page Hits, because the TLB
(16 entries) is larger than physical memory and a victim page is removed from the TLB.

FIFO with 3 frames gives 9 faults but 4 frames gives 10 faults (Belady's anomaly).

Victim order with 4 frames: FIFO `1,2,3,4,5,1`, LRU `3,4,5,1`, OPT `4,1`.

## 2. Boundary tests

| Input | Expected |
|---|---|
| Frames = 1, main string | 12 faults, 0 hits for all algorithms |
| `5, 5, 5, 5`, Frames = 4 | 1 fault, 3 hits, 3 TLB hits |
| Frames = 20, `0,1,2,...,16,0` | 18 accesses, 17 faults, 1 page hit, 0 TLB hits (page 0 left the 16-entry TLB but is still in the Page Table) |
| Frames = 256 | accepted |

## 3. Logical address mode (Input Mode = Logical Addresses)

| Input | Page | Offset | Physical address (first access, frame 0) |
|---|---:|---:|---:|
| `1025` | 4 | 1 | 1 |
| `19986` (0x4E12) | 78 | 18 | 18 |
| `0x1A4B` | 26 | 75 | 75 |

The Value column shows the byte read from `BACKING_STORE.bin` at that logical address.

## 4. Error tests

| Input | Expected message |
|---|---|
| empty Reference String | `Reference String cannot be empty.` |
| `1,a,3` | `Reference String: 'a' is not a valid number.` |
| `-1,2` | rejected (out of range) |
| Page Numbers mode, `256` | `Page numbers must be between 0 and 255` |
| Frames = `abc` | `Number of Frames: 'abc' is not a whole number.` |
| Frames = 0 or 300 | `Number of Frames must be between 1 and 256.` |
| `BACKING_STORE.bin` missing | Backing Store error dialog, counters do not change |
