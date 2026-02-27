package sample.org;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import Email.EmailSender;

public class Email_Formating {
	public static String validateStatuses(String json) throws Exception {
		ObjectMapper mapper = new ObjectMapper();
		JsonNode root = mapper.readTree(json);
		Map<String, List<String>> sectionDetails = new LinkedHashMap<>();
		new Patient_Intake_process().collectStatus("root", root, sectionDetails);

		StringBuilder summary = new StringBuilder();
		for (Map.Entry<String, List<String>> entry : sectionDetails.entrySet()) {
			String section = entry.getKey();
			List<String> values = entry.getValue();
			String joined = String.join(", ", values);

			boolean hasError = values.stream()
					.anyMatch(val -> val == null || val.equalsIgnoreCase("false") || val.toLowerCase().contains("fail")
							|| val.toLowerCase().contains("not updated") || val.toLowerCase().contains("not found")
							|| val.toLowerCase().contains("[empty]") || val.toLowerCase().contains("invalid"));

			summary.append(hasError ? "❌" : "✅").append(" ").append(section).append(" — ").append(joined).append("\n");
		}
		return summary.toString();
	}

	public static String extractRootCause(Throwable e) {
		Throwable root = e;
		while (root.getCause() != null)
			root = root.getCause();
		return "&#128205; <b>Root Cause:</b> " + escapeHtml(root.toString());
	}

	public static String escapeHtml(String input) {
		if (input == null)
			return "";
		return input.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
				.replace("'", "&#39;");
	}

	@SuppressWarnings("unused")
	private static void collectStatus(String path, JsonNode node, Map<String, List<String>> summary) {
		if (node.isObject()) {
			ObjectNode obj = (ObjectNode) node;
			JsonNode statusNode = obj.get("status");

			if (statusNode != null) {
				String statusText = statusNode.isNull() ? "null" : statusNode.asText();
				addStatus(summary, getTopSectionName(path), statusText);
			}

			for (Iterator<Map.Entry<String, JsonNode>> it = obj.fields(); it.hasNext();) {
				Map.Entry<String, JsonNode> entry = it.next();
				collectStatus(path + " > " + entry.getKey(), entry.getValue(), summary);
			}

		} else if (node.isArray()) {
			ArrayNode arr = (ArrayNode) node;
			if (arr.isEmpty()) {
				addStatus(summary, getTopSectionName(path), "[empty]");
			} else {
				for (int i = 0; i < arr.size(); i++) {
					collectStatus(path + "[" + i + "]", arr.get(i), summary);
				}
			}
		}
	}

	private static void addStatus(Map<String, List<String>> summary, String section, String status) {
		summary.computeIfAbsent(section, k -> new ArrayList<>()).add(status);
	}

	private static String getTopSectionName(String path) {
		String[] parts = path.split(">");
		return parts.length >= 2 ? parts[1].trim() : path;
	}

	public static void main(String[] args) throws Exception {

		String[] emails1 = { "anbarasan.v@yosicare.com" };

		try {
			Patient_Intake_process pat = new Patient_Intake_process();

//			pat.Self_Scheduling();
//			pat.Yopmail();
//			pat.Intake_Completion();
//			pat.SelfCheckInCompletion();
//			pat.Yosi_Dashboard();
			String validationSummary = pat.Emr_Push_Results();

			// Send success email
			EmailSender.sendAdhocEmail(emails1, "SALES DEMO - ATHENA REGRESSION AUTOMATION SCRIPT - SUCCESS",
					"""
													<table cellpadding="0" cellspacing="0" border="0" style="width:100%%;max-width:600px;min-width:300px;font-family:sans-serif;border:1px solid #ddd;">
													  <tbody>
													    <tr>
													      <td style="padding:20px">
													        <div style="font-size:15px;color:#333;"><font face="georgia, serif">
													         <p><strong>Dear Team,</strong></p>


							<div><p>We’re pleased to report that the Sales Demo – Athena Automation Regression Script has completed successfully.</p></div>
													          <hr style="border:none; border-top:1px solid green; margin:15px 0;">

													          <ul style="padding-left:20px;">
													            <p><span style="color:Blue;">&#9989; Appointment Booking Via Scheduling</span></p>
													            <p><span style="color:Blue;">&#9989; Intake</span></p>
													            <p><span style="color:Blue;">&#9989; Payment and CC on File</span></p>
													            <p><span style="color:Blue;">&#9989; Dashboard</span></p>
													            <p><span style="color:Blue;">&#9989; AutoCheck-in</span></p>
													            <p><span style="color:Blue;">&#9989; Survey</span></p>
													            <p><span style="color:Blue;">&#9989; On-Demand</span></p>
													            <p><span style="color:Blue;">&#9989; EMR Push Summary</span></p>
													            
													          </ul>



													          <br>
													          <div style="text-align:center;color:#555;">Thank you!</div>
													          <br>
													          <table style="font-family:&quot;Times New Roman&quot;;min-width:200px"><tbody><tr><td><div style="font-family:verdana;color:rgb(0,142,159);font-weight:700;padding:0px;font-size:16px">Anbarasan V</div></td></tr><tr><td><div style="font-family:verdana;color:rgb(136,136,136);font-weight:700;padding:0px;font-size:12px">Test Engineer</div></td></tr><tr><td><div style="font-family:verdana;color:rgb(136,136,136);padding:0px;font-size:12px;margin-bottom:5px">Quality Assurance Team</div></td></tr><tr style="margin:10px 0px"><td><div style="display:flex;margin:2px 0px"><img src="https://lh3.google.com/u/0/d/1_V8O5MgyR0WglYiz_KKX9wOAsZE_N3QY=w1920-h912-iv1" width="15" height="15" style="display:block;margin-top: 2px;" class="CToWUd" data-bit="iit"><p style="font-family:verdana;color:rgb(51,51,51);padding:0px;font-size:12px;margin:0px 0px 0px 8px">+91 8148512742</p></div><div style="display:flex;margin:2px 0px"><img src="https://lh3.google.com/u/0/d/1I7a0gDUEXWrOTMrHWYUgWmiaWwE_mX5b=w1920-h912-iv1" width="15" height="10" style="display:block;margin-top: 4px;" class="CToWUd" data-bit="iit"><p style="font-family:verdana;color:rgb(51,51,51);padding:0px;font-size:12px;margin:0px 0px 0px 8px"><a href="mailto:anbarasan.v@yosicare.com" target="_blank">anbarasan.v@yosicare.com</a></p></div><div style="display:flex;margin:2px 0px"><img src="https://lh3.google.com/u/0/d/1w_RZdG7gMh-a6quEig2NKepIcPKsGota=w1920-h912-iv1" width="15" height="12" style="display:block;margin-top: 3px;" class="CToWUd" data-bit="iit"><p style="font-family:verdana;color:rgb(51,51,51);padding:0px;font-size:12px;margin:0px 0px 0px 8px"><a href="https://www.yosi.health/">www.yosi.health</a></p></div></td></tr><tr><td><div style="display:flex"><div><p dir="ltr" style="line-height:1.38;margin-top:0pt;margin-bottom:0pt"><span style="font-size:10pt;color:rgb(0,0,0);background-color:transparent;vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden;width:116px;height:47px"><img src="https://lh5.googleusercontent.com/KnRc381l5GqYdTgFTmdmTrDzJQiqamA50CCBMVPZ_vorOUD6GfaAlp7DqGQ811nzkVwr-3OZ8CGNGdh0MfE-zYBPrkn75WZN4EgEfIJNVd1q0HBhVts1mMx3Dxh3g2YgLrpkXJj1xG1r9CHMDmXRn3Y" width="116" height="47" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></span></span></p></div><div dir="ltr" style="margin:16px 16px 0pt;width:max-content"><span style="background-color:transparent;font-size:4pt;color:rgb(0,0,0);vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden"><a href="https://www.facebook.com/YosiHealth/" style="color:rgb(17,85,204)" target="_blank" data-saferedirecturl="https://www.google.com/url?q=https://www.facebook.com/YosiHealth/&amp;source=gmail&amp;ust=1734693846117000&amp;usg=AOvVaw0HSGBMRV46-c6gQy8dI4H5"><img src="https://lh4.googleusercontent.com/fPp4Z1M5k18FrPxb_brvuhgJZq27sxhwNqLEXcMfxvSScMOuIqWVwmoVqfMte07xD61m9-mtQ8hS0lWui6n7LQWCY6vcrXXKfU26rpsik3j_tC0B2Ci1gAUvZ8GHgoia-syw7gSogKD3o1bSSGjPy1g" width="18" height="18" alt=" Facebook" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></a></span></span>&nbsp;<span style="background-color:transparent;font-size:4pt;color:rgb(0,0,0);vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden"><a href="https://www.linkedin.com/company/yosihealth" style="color:rgb(17,85,204)" target="_blank" data-saferedirecturl="https://www.google.com/url?q=https://www.linkedin.com/company/yosihealth&amp;source=gmail&amp;ust=1734693846117000&amp;usg=AOvVaw1X5fPok9HE6ED6fWZ1iUGO"><img src="https://lh4.googleusercontent.com/zVPAaamawc5C4MnSVTzirYus-dBd4BmCLRN0qtbbsAz-6kHmLTvhNseUDgHSFmQwgLx-vJm_0yrCXzRCMu-eERkk6MNCm09WH9pryaXb5feMa-7_vFB2ZRgEL4FPG-Qpz20d3pw43_2nnUg2nPt9kqM" width="18" height="18" alt=" LinkedIn" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></a></span></span>&nbsp;<span style="background-color:transparent;font-size:4pt;color:rgb(0,0,0);vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden"><a href="https://twitter.com/YosiHealth" style="color:rgb(17,85,204)" target="_blank" data-saferedirecturl="https://www.google.com/url?q=https://twitter.com/YosiHealth&amp;source=gmail&amp;ust=1734693846117000&amp;usg=AOvVaw00smuMqNdpGzs2oCQa0ap2"><img alt="Twitter" src="https://lh6.googleusercontent.com/XXCInbHIsIhht3FL6KbDLw16pQh2vPVkcUxKC68odsKfPB4B213BzH5p8X3itgn5eao8ISx0CqgGucXH4Z_62-Dd75HDE6XGDQ77DIcB-t2W5PR-nz1B8hFwjwpWXxM9GRH-SQNyPJ94W8ubQXES0tA" width="18" height="18" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></a></span></span></div></div></td></tr></tbody></table>
													        </div>
													      </td>
													    </tr>
													  </tbody>
													</table>
													"""
							.formatted(validationSummary),
					null);
//	          <div style="margin-top:20px;">
//	            <p><strong>EMR Push Validation Summary:</strong></p>
//	            <div style="white-space:pre-wrap;font-family:monospace;font-size:13px;color:green;border:1px solid #c8e6c9;padding:10px;background:#f1f8e9;">
//	              %s
//	            </div>
//	          </div>

		} catch (Exception e) {
			String rootIssue = extractRootCause(e);
			EmailSender.sendAdhocEmail(emails1, "SALES DEMO - ATHENA REGRESSION AUTOMATION SCRIPT - FAILURE",
					"""
							<table cellpadding="0" cellspacing="0" border="0" style="width:100%%;max-width:600px;min-width:300px;font-family:sans-serif;border:1px solid #ddd">
							  <tbody>
							    <tr>
							      <td style="padding:20px">
							        <div style="font-size:15px;color:#333;"><font face="georgia, serif">
							          <p><strong>Dear Team,</strong></p>

							          <h2 style="text-align:center;color:#d32f2f;margin-top:20px;">&#128680; Automation Alert:</h2>

							          <div><p>The Sales Demo – Athena Regression Script has failed during execution.</p></div>

							          <div style="margin:15px 0;padding:10px;background:#fbe9e7;border-left:5px solid #d32f2f;color:#c62828;font-family:monospace;font-size:13px;white-space:pre-wrap;">
							            %s
							          </div>

							          <p style="text-align:center;color:#555;">Please check the logs for the full stack trace.</p>

							          <br>
							          <table style="font-family:&quot;Times New Roman&quot;;min-width:200px"><tbody><tr><td><div style="font-family:verdana;color:rgb(0,142,159);font-weight:700;padding:0px;font-size:16px">Anbarasan V</div></td></tr><tr><td><div style="font-family:verdana;color:rgb(136,136,136);font-weight:700;padding:0px;font-size:12px">Test Engineer</div></td></tr><tr><td><div style="font-family:verdana;color:rgb(136,136,136);padding:0px;font-size:12px;margin-bottom:5px">Quality Assurance Team</div></td></tr><tr style="margin:10px 0px"><td><div style="display:flex;margin:2px 0px"><img src="https://lh3.google.com/u/0/d/1_V8O5MgyR0WglYiz_KKX9wOAsZE_N3QY=w1920-h912-iv1" width="15" height="15" style="display:block;margin-top: 2px;" class="CToWUd" data-bit="iit"><p style="font-family:verdana;color:rgb(51,51,51);padding:0px;font-size:12px;margin:0px 0px 0px 8px">+91 8148512742</p></div><div style="display:flex;margin:2px 0px"><img src="https://lh3.google.com/u/0/d/1I7a0gDUEXWrOTMrHWYUgWmiaWwE_mX5b=w1920-h912-iv1" width="15" height="10" style="display:block;margin-top: 4px;" class="CToWUd" data-bit="iit"><p style="font-family:verdana;color:rgb(51,51,51);padding:0px;font-size:12px;margin:0px 0px 0px 8px"><a href="mailto:anbarasan.v@yosicare.com" target="_blank">anbarasan.v@yosicare.com</a></p></div><div style="display:flex;margin:2px 0px"><img src="https://lh3.google.com/u/0/d/1w_RZdG7gMh-a6quEig2NKepIcPKsGota=w1920-h912-iv1" width="15" height="12" style="display:block;margin-top: 3px;" class="CToWUd" data-bit="iit"><p style="font-family:verdana;color:rgb(51,51,51);padding:0px;font-size:12px;margin:0px 0px 0px 8px"><a href="https://www.yosi.health/">www.yosi.health</a></p></div></td></tr><tr><td><div style="display:flex"><div><p dir="ltr" style="line-height:1.38;margin-top:0pt;margin-bottom:0pt"><span style="font-size:10pt;color:rgb(0,0,0);background-color:transparent;vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden;width:116px;height:47px"><img src="https://lh5.googleusercontent.com/KnRc381l5GqYdTgFTmdmTrDzJQiqamA50CCBMVPZ_vorOUD6GfaAlp7DqGQ811nzkVwr-3OZ8CGNGdh0MfE-zYBPrkn75WZN4EgEfIJNVd1q0HBhVts1mMx3Dxh3g2YgLrpkXJj1xG1r9CHMDmXRn3Y" width="116" height="47" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></span></span></p></div><div dir="ltr" style="margin:16px 16px 0pt;width:max-content"><span style="background-color:transparent;font-size:4pt;color:rgb(0,0,0);vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden"><a href="https://www.facebook.com/YosiHealth/" style="color:rgb(17,85,204)" target="_blank" data-saferedirecturl="https://www.google.com/url?q=https://www.facebook.com/YosiHealth/&amp;source=gmail&amp;ust=1734693846117000&amp;usg=AOvVaw0HSGBMRV46-c6gQy8dI4H5"><img src="https://lh4.googleusercontent.com/fPp4Z1M5k18FrPxb_brvuhgJZq27sxhwNqLEXcMfxvSScMOuIqWVwmoVqfMte07xD61m9-mtQ8hS0lWui6n7LQWCY6vcrXXKfU26rpsik3j_tC0B2Ci1gAUvZ8GHgoia-syw7gSogKD3o1bSSGjPy1g" width="18" height="18" alt=" Facebook" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></a></span></span>&nbsp;<span style="background-color:transparent;font-size:4pt;color:rgb(0,0,0);vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden"><a href="https://www.linkedin.com/company/yosihealth" style="color:rgb(17,85,204)" target="_blank" data-saferedirecturl="https://www.google.com/url?q=https://www.linkedin.com/company/yosihealth&amp;source=gmail&amp;ust=1734693846117000&amp;usg=AOvVaw1X5fPok9HE6ED6fWZ1iUGO"><img src="https://lh4.googleusercontent.com/zVPAaamawc5C4MnSVTzirYus-dBd4BmCLRN0qtbbsAz-6kHmLTvhNseUDgHSFmQwgLx-vJm_0yrCXzRCMu-eERkk6MNCm09WH9pryaXb5feMa-7_vFB2ZRgEL4FPG-Qpz20d3pw43_2nnUg2nPt9kqM" width="18" height="18" alt=" LinkedIn" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></a></span></span>&nbsp;<span style="background-color:transparent;font-size:4pt;color:rgb(0,0,0);vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden"><a href="https://twitter.com/YosiHealth" style="color:rgb(17,85,204)" target="_blank" data-saferedirecturl="https://www.google.com/url?q=https://twitter.com/YosiHealth&amp;source=gmail&amp;ust=1734693846117000&amp;usg=AOvVaw00smuMqNdpGzs2oCQa0ap2"><img alt="Twitter" src="https://lh6.googleusercontent.com/XXCInbHIsIhht3FL6KbDLw16pQh2vPVkcUxKC68odsKfPB4B213BzH5p8X3itgn5eao8ISx0CqgGucXH4Z_62-Dd75HDE6XGDQ77DIcB-t2W5PR-nz1B8hFwjwpWXxM9GRH-SQNyPJ94W8ubQXES0tA" width="18" height="18" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></a></span></span></div></div></td></tr></tbody></table>
							        </div>
							      </td>
							    </tr>
							  </tbody>
							</table>
							"""
							.formatted(rootIssue),
					null);

			e.printStackTrace();
			System.exit(1);
		}

	}

}
