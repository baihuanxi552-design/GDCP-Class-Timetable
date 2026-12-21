import XCTest

final class TimetableUITests: XCTestCase {
    private func capture(_ name: String) {
        let photo = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        photo.name = name
        photo.lifetime = .keepAlways
        add(photo)
    }

    @MainActor
    func testAddSwitchEditDeleteAndRelaunch() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(zh-Hans)", "-AppleLocale", "zh_CN"]
        app.launch()
        let add = app.buttons["newCourse"]
        XCTAssertTrue(add.waitForExistence(timeout: 20))
        capture("01-welcome")
        add.tap()
        let name = app.textFields["courseName"]
        XCTAssertTrue(name.waitForExistence(timeout: 8))
        name.tap()
        name.typeText("Studio")
        app.buttons["saveCourse"].tap()
        let card = app.buttons["dayCard"].firstMatch
        XCTAssertTrue(card.waitForExistence(timeout: 10))
        capture("02-day")
        let tabs = app.navigationBars.firstMatch.frame.maxY + 33
        func tapTab(_ fraction: CGFloat) {
            app.coordinate(withNormalizedOffset: .zero)
                .withOffset(CGVector(dx: app.frame.width * fraction, dy: tabs)).tap()
        }
        tapTab(0.69)
        XCTAssertTrue(app.buttons["weekday-1"].waitForExistence(timeout: 8))
        capture("03-week")
        let week = app.staticTexts["activeWeek"]
        XCTAssertTrue(week.waitForExistence(timeout: 5))
        let original = week.label
        // Select another visible week in the second Miuix TabRow.
        for x in [0.23, 0.77, 0.44] {
            app.coordinate(withNormalizedOffset: .zero)
                .withOffset(CGVector(dx: app.frame.width * CGFloat(x), dy: tabs + 51)).tap()
            if week.label != original { break }
        }
        XCTAssertNotEqual(week.label, original)
        capture("04-select-week")
        tapTab(0.31)
        XCTAssertTrue(card.waitForExistence(timeout: 8))
        card.tap()
        let edit = app.buttons["editCourse"]
        XCTAssertTrue(edit.waitForExistence(timeout: 8))
        edit.tap()
        XCTAssertTrue(name.waitForExistence(timeout: 8))
        name.tap()
        name.typeText("2")
        app.buttons["saveCourse"].tap()
        XCTAssertTrue(app.staticTexts["Studio2"].waitForExistence(timeout: 8))
        capture("05-edited-course")
        app.terminate()
        app.launch()
        XCTAssertTrue(card.waitForExistence(timeout: 15))
        card.tap()
        XCTAssertTrue(app.staticTexts["Studio2"].waitForExistence(timeout: 8))
        app.buttons["deleteCourse"].tap()
        let confirm = app.buttons.matching(NSPredicate(format: "label CONTAINS 'Studio2'")).firstMatch
        XCTAssertTrue(confirm.waitForExistence(timeout: 8))
        confirm.tap()
        XCTAssertTrue(app.buttons["importFile"].waitForExistence(timeout: 8))
        app.terminate()
        app.launch()
        XCTAssertTrue(app.buttons["importFile"].waitForExistence(timeout: 15))
        XCTAssertFalse(card.exists)
    }
}
