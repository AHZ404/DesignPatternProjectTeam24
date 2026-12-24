# Non-Profit Organization Management System

Design Patterns project, Team 24. A Java Swing desktop program to manage donations, beneficiaries, volunteers, events and messages.

## How to run

Use a full JDK with Swing. The project was tested with OpenJDK 21. The code targets Java 17 or newer.

| | Start the program | Run the tests |
| :--- | :--- | :--- |
| Windows | double-click `run.bat` | `.\run.bat test` |
| Mac or Linux | `sh run.sh` | `sh run.sh test` |
| IntelliJ | open this folder, then run `src/Main.java` | run a class in `tests/` |

Always extract the zip into a new, empty place. Extracting over an older copy mixes old and new files, and the old ones do not compile.

In IntelliJ, select your installed JDK under File > Project Structure > Project. Run from the folder containing `data` and `lib`. Both test launchers run ProjectTest, DonationProxyTest, EventFlowTest and Phase2Test in separate processes using temporary data.

## Users

| User | How to log in | What they can do |
| :--- | :--- | :--- |
| Admin | password `admin` | Manage everything |
| Donor | choose or create an account | Donate, see own receipts, sign up for events |
| Volunteer | choose or create an account | Accept tasks, log hours, see certificates, sign up for events |
| Beneficiary | choose or create an account | Ask for help, follow requests, sign up for events |

## Demonstration

The bundled database contains fictional examples. Payments and external communication use local simulators. Email, SMS and public posts appear in the application and console. No live transaction, external delivery or social platform account is involved. The role picker and fixed administrator password are intended for a classroom demo.

1. Open Dashboard as Admin. Two pending hour records belong to Mona Adel. Select both in Volunteer hours, approve together, then use Undo and Redo before issuing a certificate. A queued record must be run or discarded first. The decision log and queue survive a restart. Undo, redo and pinned selections belong to the current session.
2. Choose Mona under Volunteer and accept Book collection. As Admin, start the task under Tasks to display the outreach instructions. Mark the accepted assignment as completed in Assignments, then finish the task. For a new example, use today’s date and add matching availability first.
3. Under Requests, give Nour Ali the remaining six notebooks. The inventory and the request status update together. Open Impact to record an outcome.
4. Open Donations > Summary and select a date range including December 2026. Compare each donor’s My donations list. Receipts, tax statements and attendance reports can be printed using the desktop print dialog.
5. In Events, select Winter book drive and send a reminder. Open Tickets to check in a registered attendee, then use Events > Attendance. This example runs from 23 December 2026 to 23 January 2027. For a later demo create a current event with a start in the past and an end in the future.

### Rules for hours

Start the task before recording time or completing an assignment. Log the work date within the scheduled dates, up to today. Pending and approved hours together cannot exceed the assignment duration or 24 hours per volunteer per day. Rejected entries release their time. Undo protects previously issued certificates.

## Command in Volunteer hours

The controller assigns Approve to the on button and Reject to the off button in each slot. SELECTED uses the current table selection. PINNED remembers the chosen records after the selection changes. NoCommand handles an empty slot without adding a log entry or undo step. A single record uses a concrete command. Multiple records use a MacroCommand that undoes in reverse order. The invoker keeps undo and redo stacks. CommandLog saves each completed decision and CommandQueue holds decisions for later execution.

## Where each design pattern is

Search the source for `DESIGN PATTERN:` to find the main classes and their roles.

| Pattern | Folder in `src/` | Classes and roles | Where to show it in the program |
| :--- | :--- | :--- | :--- |
| **Command** | `volunteer/command` | `Command` (interface), `ApproveHoursCommand` and `RejectHoursCommand` (concrete commands), `MacroCommand` (several commands as one), `NoCommand` (empty slot), `CommandInvoker` (on/off slots, undo and redo), `CommandLog` (logging), `CommandQueue` (run later). Receiver: `VolunteerService`. Client: `VolunteerController` | Admin > Volunteer hours. Select two pending rows and click Approve (macro), then Undo, Redo, Decision log |
| **State** | `volunteer/state` | `VolunteerAssignment` (context), `AssignmentState` (state), `PendingState`, `AcceptedState`, `DeclinedState`, `CompletedState`, `CancelledState` | Volunteer > My assignments > Accept. Admin > Tasks > Start. Admin > Assignments > Mark as completed |
| **Template Method** | `volunteer/template` | `VolunteerTask.startTask()` (template method), `startInstructions()` (abstract step), `extraInstructions()` (hook), `FundraiserTask`, `WorkshopTask`, `OutreachTask` | Admin > Tasks > Start. The report is different for each task type |
| **Factory** | `volunteer/factory`, `communication/factory` | `VolunteerTaskFactory`, `CommunicationChannelFactory` | Admin > Tasks > Add task. Admin > Messages > New message |
| **Adapter** | `communication/adapter` | `CommunicationChannel` (target), `EmailChannelAdapter`, `SmsChannelAdapter`, `SocialMediaChannelAdapter` (adapters), `SmtpEmailClient`, `SmsGatewayApi`, `SocialMediaApi` (adaptees) | Admin > Messages. Send by email, then by SMS |
| **Facade** | `facade` | `AdminDashboardFacade` in front of the five services | Admin > Dashboard |
| **Proxy** | `donation/proxy` | `DonationAccess` (subject), `DonationProxy` (protection proxy), `donation/service/DonationService` (real subject) | A donor sees only their own donations; the admin sees all |
| **Strategy** | `donation/strategy` | `IPaymentStrategy`, `CashPayment`, `CreditCardPayment`, `DebitCardPayment`, `CheckPayment`, `InKindPayment`. Context: `donation/model/Donation` | Donations > Add donation > Payment method |
| **Decorator** | `donation/decorator` | `PaymentDecorator`, `FeeCoveredPayment` | Add donation with a card, and tick "Donor also pays the 3% card fee" |
| **Singleton** | `database` | `JsonRepository.getInstance()` | One database object for the whole program |
| **Observer** | `database`, `ui` | `JsonRepository` (subject), `DatabaseObserver` (observer), `ui/Page` (concrete observer) | Record a donation, then open Inventory: it is already updated |

## Folders

Each module (`donation`, `beneficiary`, `volunteer`, `event`, `communication`) follows MVC:
`model` holds the data, `view` holds the screens, `controller` connects a screen to the service, and `service` holds the rules.

| Folder | What is inside |
| :--- | :--- |
| `src/app` | Login, main window, and the menu of each user |
| `src/ui` | Shared parts of all screens: list page, profile page, form |
| `src/database` | Saves and loads `data/database.json` |
| `tests` | Automatic tests. They use a temporary database, not yours |
| `docs` | Open the editable class diagram `ClassDiagram.drawio` in diagrams.net |

## CRUD table of the beneficiary module

C = create, R = read, U = update, D = delete. Help records are history, so they are never deleted.

| Requirement | Beneficiary | NeedAssessment | AssistanceRequest | Resource | ResourceDistribution | ServiceRecord | ImpactRecord |
| :--- | :-: | :-: | :-: | :-: | :-: | :-: | :-: |
| BEN-01 Register beneficiary | C | | | | | | |
| BEN-02 View, search, update, delete profile | RUD | | | | | | |
| BEN-03 Record needs assessment | R | CR | | | | | |
| BEN-04 Create, track and cancel requests | R | | CRU | R | | | |
| BEN-05 Distribute resources | R | | RU | RU | CR | | |
| BEN-06 Record delivered services | R | | RU | | | CR | |
| BEN-07 View assistance history | R | R | R | R | R | R | R |
| BEN-08 Manage inventory | | | | CRUD | | | |
| BEN-09 Monitor program impact | R | R | R | | R | R | CR |
| BEN-10 Change needs status | U | | | | | | |
