package sample.org;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.options.WaitForSelectorState;

public class intake_pageLoading {

	public static void pageLoader(Page page) throws Exception {
		try {
			page.waitForSelector("div.common-loader",
					new Page.WaitForSelectorOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(2000));
		} catch (PlaywrightException ignored) {

		}
		page.waitForSelector("div.common-loader",
				new Page.WaitForSelectorOptions().setState(WaitForSelectorState.HIDDEN));
	}

	public static void loading(Page page) throws Exception {
		try {
			page.waitForSelector("div[class='loading-page']",
					new Page.WaitForSelectorOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000));
		} catch (PlaywrightException ignored) {

		}
		page.waitForSelector("div[class='loading-page']",
				new Page.WaitForSelectorOptions().setState(WaitForSelectorState.HIDDEN));
	}

	public static void processing(Page page) throws Exception {
		try {
			page.waitForSelector("button[data-value='A'][disabled]",
					new Page.WaitForSelectorOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(2000));
		} catch (PlaywrightException ignored) {

		}
		page.waitForSelector("button[data-value='A'][disabled]",
				new Page.WaitForSelectorOptions().setState(WaitForSelectorState.HIDDEN));
	}

	public static void poploader(Page page) throws Exception {
		try {
			page.waitForSelector("div[class='modal p-2 fade show']",
					new Page.WaitForSelectorOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(2000));
		} catch (PlaywrightException ignored) {

		}
		page.waitForSelector("div[class='modal p-2 fade show']",
				new Page.WaitForSelectorOptions().setState(WaitForSelectorState.HIDDEN));
	}

	public static void paid(Page page) throws Exception {
		try {
			page.waitForSelector("button[name='submitpinfo'][disabled]",
					new Page.WaitForSelectorOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(2000));
		} catch (PlaywrightException ignored) {

		}
		page.waitForSelector("button[name='submitpinfo'][disabled]",
				new Page.WaitForSelectorOptions().setState(WaitForSelectorState.HIDDEN));
	}

}
