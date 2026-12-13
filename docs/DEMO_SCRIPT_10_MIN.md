# FixFlow Project 2 Demonstration Script

Target length: 8 to 9 minutes. Record the real application and your own voice.
If this is pair work, both members must speak.

## 0:00 to 0:45 - Introduction

State the project title and explain the continuation from Project 1. Show Home
and name its four workspaces and six-step repair flow. Mention that Apache
Derby runs embedded and needs no separate server.

On-screen evidence: Home cards, Home workflow, and the `ui`, `service`,
`repository`, `dao` and `domain` packages.

## 0:45 to 1:25 - Visitor registration

Open Visitors, register a test visitor, and point out that the table refreshes
through the Observer event bus.

On-screen evidence: `VisitorsPanel.addVisitor`, `RepairService.addVisitor`,
`DerbyVisitorDao.replaceAll`.

## 1:25 to 2:10 - Repairer skills

Add a repairer with one or more skills and show availability. Explain that job
assignment matches the item's required skill and excludes an actively occupied
repairer.

On-screen evidence: Repairers screen and `SkillBasedRepairerMatcher`.

## 2:10 to 3:00 - Session capacity and waitlist

Create a session with capacity 1. Register two jobs for that session. The first
job becomes Queued and the second becomes Waitlisted.

On-screen evidence: `RepairSession.tryAddToQueue`, the job table column Status,
and `RepairService.registerRepairJob`.

## 3:00 to 3:50 - Job registration and polymorphism

Register an electronic, textile or bicycle item. Point out that the item's
concrete class supplies its required skill, safety rule and database fields.

On-screen evidence: `ElectronicItem`, `TextileItem`, `BicycleItem` and the Job
dialog.

## 3:50 to 4:45 - Assignment and lifecycle

Select a queued job, assign an eligible repairer, then advance the status
through In Repair and Completed. Enter an outcome note. Show that invalid jumps
are not offered in the status dialog.

On-screen evidence: `RepairService.findEligibleRepairers`,
`RepairJob.changeStatus`, and `getAllowedNextStatuses`.

## 4:45 to 5:30 - Search and Overview

Search by visitor name, item description and status. Return to Overview and
show metrics, recent jobs and status distribution.

On-screen evidence: `RepairService.searchJobs`, `DashboardPanel`, and the SQL
status-count query.

## 5:30 to 6:15 - Persistence after restart

Close the application, run it again, and show that the same visitors, sessions
and jobs remain. State that `DatabaseManager` uses Derby Embedded and creates
the schema automatically.

## 6:15 to 7:15 - AI-generated defect, corrective commit and test

Explain the defect found during verification:

- The generated DAO search omitted visitor names.
- The regression test `daoSearchFindsJobsByVisitorName` failed with expected 1
  and actual 0.
- Commit `4ed4f19` joined the jobs and visitors tables and added visitor-name
  search.
- The regression test and the full 11-test suite now pass.

On-screen evidence: terminal test result, `DerbyRepairJobDao`, and the commit in
Git history.

## 7:15 to 8:00 - Tests and architecture close

Run `mvnw.cmd clean test`. Show 11 tests with zero failures. End by naming the
main separation-of-concerns evidence: Swing does not execute SQL, the service
does not construct database rows, and the DAO does not contain GUI logic.

## Pre-recording checklist

- Remove test data or create a clean demonstration database.
- Make the application window readable at 1080p.
- Confirm every spoken claim matches the submitted code and commits.
- Confirm the recording is no longer than 10 minutes.
- Confirm every group member speaks if the submission is pair work.
