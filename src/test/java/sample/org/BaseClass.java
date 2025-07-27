package sample.org;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

public class BaseClass {
	public static void healthhistory(Page page, String quest, String option, String addbtn)
			throws InterruptedException {
		// Wait for the "Yes" strong element inside the div with data-accessname = quest
		Locator yesElement = page.locator("//div[@data-accessname='" + quest + "']//strong[contains(.,'Yes')]");
		yesElement.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
		yesElement.click();

		// Wait a bit (simulate Thread.sleep)
		page.waitForTimeout(2000);

		// Locate the textbox span and click to activate the search input
		Locator pastMediList = page.locator("span[role='textbox']")
				.filter(new Locator.FilterOptions().setHasText("Type to search or select from the list"));

		int count = pastMediList.count();
		System.out.println("Found " + count + " matching textbox spans.");

		for (int i = 0; i < count; i++) {
			Locator pastMedi = pastMediList.nth(i);
			pastMedi.scrollIntoViewIfNeeded();
			pastMedi.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
			pastMedi.click();

			page.waitForTimeout(1000); // optional pause between each interaction

		}
		// Fill the search input
		Locator pastMedicals = page.locator("input[type='search']");
		pastMedicals.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
		pastMedicals.fill(option);

		// Wait and select option
		Locator optionLocator = page.locator("//ul//*[text()='" + option + "']");
		optionLocator.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

		// Use keyboard to select
		page.keyboard().press("ArrowDown");
		page.keyboard().press("Enter");

		// Scroll to the add button and click
		Locator add = page.locator("//div[@data-accessname='" + addbtn + "'][@data-type='form-submit']");
		add.scrollIntoViewIfNeeded();
		page.waitForTimeout(1000);
		add.click();
		page.waitForTimeout(2000);

		// Locate and click the Continue button (first span containing 'Continue')
		Locator contin = page.locator("(//span[contains(.,'Continue')])[1]");
		contin.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
		contin.click();
	}

}
