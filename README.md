# Virtual Memory Manager

**F.CSM302 Үйлдлийн систем** · Бие даалт · Хуваарилалтын код **IV-2-15**

*Operating System Concepts* (10th ed.) номын 10-р бүлгийн Programming Project
"Designing a Virtual Memory Manager"-ийг Java + JavaFX дээр хэрэгжүүлсэн симуляц.

- 16 бит логик хаяг → 8 бит Page Number + 8 бит Offset → физик хаяг
- 16 мөртэй TLB, Page Table, `BACKING_STORE.bin`-ээс demand paging
- FIFO, LRU, OPT хуудас солих алгоритм
- Page/frame animation, Next Step / Auto Play / Reset, Page Table, Simulation History,
  Page Fault Rate, TLB Hit Rate, алгоритмын дотоод төлөв (FIFO дараалал, LRU дараалал,
  OPT дараагийн хэрэглээ), TLB-ийн агуулга

## Quick Start

Шаардлага: **JDK 25**, **Maven 3.9+**. JavaFX-ийг Maven өөрөө татна
(Linux x86_64 / ARM64, macOS Intel / Apple Silicon, Windows).

```bash
git clone https://github.com/Bayaraa0516/virtual-memory-manager.git
cd virtual-memory-manager
mvn clean install      # build + test
mvn javafx:run         # програмыг нээх
```

Програмыг төслийн үндсэн хавтаснаас ажиллуулна (`BACKING_STORE.bin` тэнд байх ёстой).

Үндсэн жишээ: Number of Frames = 4, Reference String = `1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5`

| Алгоритм | Page Faults | Page Hits | TLB Hits |
|---|---:|---:|---:|
| FIFO | 10 | 2 | 2 |
| LRU  | 8  | 4 | 4 |
| OPT  | 6  | 6 | 6 |

Бусад тест (frames 1–3, boundary, logical address, error): [examples/test-cases.md](examples/test-cases.md)

## Тест

```bash
mvn test
```

Хүлээгдсэн үр дүн: `Tests run: 46, Failures: 0, Errors: 0, Skipped: 0`.

| Тестийн класс | Юуг шалгана |
|---|---|
| `AddressTranslatorTest` | хаяг задлах, физик хаяг, оролт parse хийх |
| `PhysicalMemoryTest` | frame хуваарилалт |
| `PageReplacementTest` | FIFO/LRU/OPT fault тоо (frames 1–4), Belady's anomaly, victim дараалал, OPT тогтвортой байдал |
| `VirtualMemorySimulatorTest` | TLB hit/miss, TLB eviction, Backing Store, rate, reset, алдааны үед тоолуур |

## Баримт бичиг

| Баримт | Файл |
|---|---|
| Final Report (БД2) | [IV-2-15_Final_Report.pdf](docs/final-report/IV-2-15_Final_Report.pdf) (эх: [final_report.tex](docs/final-report/final_report.tex)) |
| Шүүмжийн хариу ба дахин туршилт | [docs/final-report/bd2_reviewer_responses.tex](docs/final-report/bd2_reviewer_responses.tex) |
| User / Operational Manual | [IV-2-15_Manual.pdf](docs/manual/IV-2-15_Manual.pdf) (эх: [manual.tex](docs/manual/manual.tex)) |
| Poster | [docs/poster/IV-2-15_Poster.pdf](docs/poster/IV-2-15_Poster.pdf) |
| Тестийн өгөгдөл | [examples/test-cases.md](examples/test-cases.md) |

Эцсийн хувилбарын PDF-үүд [Releases](https://github.com/Bayaraa0516/virtual-memory-manager/releases) хэсэгт байна.

## Бүтэц

```
src/main/java/mn/edu/vmm/
  Main.java            JavaFX эхлэл
  algorithm/           FIFO, LRU, OPT
  core/                VirtualMemorySimulator, AddressTranslator, TLB, BackingStore
  model/               Page, Frame, PageTable, PhysicalMemory, SimulationResult
  ui/                  DashboardView, MainController
src/test/java/         JUnit 5 тестүүд
examples/              тестийн өгөгдөл ба хүлээгдсэн үр дүн
docs/                  Final Report, Manual, Poster
BACKING_STORE.bin      65 536 байт (256 page × 256 байт)
```

## Баг

Д.Баттөмөр, Т.Мянхай, Д.Баярням, А.Даваацэнгэл, Э.Дөлгөөн, А.Анар

## Ашигласан эх сурвалж

- A. Silberschatz, P. B. Galvin, G. Gagne, *Operating System Concepts*, 10th ed., Wiley, 2018
- OpenJFX, JUnit 5, Apache Maven баримт бичиг
