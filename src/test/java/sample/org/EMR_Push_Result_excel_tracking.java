package sample.org;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public class EMR_Push_Result_excel_tracking {
	public void collectStatus(String path, JsonNode node, Map<String, List<String>> summary) {
		String lowerPath = path.toLowerCase();

		if (lowerPath.contains("health_history_athena")) {
			String section = getTopSectionName(path);
			addStatus(summary, section, "health_history_athena: [More athena fields...]");
			return;
		}

		if (node.isObject()) {
			ObjectNode obj = (ObjectNode) node;
			String section = getTopSectionName(path);

			for (Iterator<Map.Entry<String, JsonNode>> it = obj.fields(); it.hasNext();) {
				Map.Entry<String, JsonNode> entry = it.next();
				String key = entry.getKey();
				JsonNode valNode = entry.getValue();

				if (key.equalsIgnoreCase("health_history_athena")) {
					addStatus(summary, section, "health_history_athena: [More athena fields...]");
					continue;
				}

				if (valNode.isValueNode()) {
					String value = valNode.asText().trim();
					addStatus(summary, section, key + ": " + value);
				} else if (valNode.isArray()) {
					ArrayNode arr = (ArrayNode) valNode;
					if (arr.isEmpty()) {
						addStatus(summary, section, key + ": [empty]");
					} else {
						List<String> items = new ArrayList<>();
						for (JsonNode item : arr) {
							if (item.isValueNode()) {
								items.add(item.asText());
							}
						}
						if (!items.isEmpty()) {
							addStatus(summary, section, key + ": [" + String.join(", ", items) + "]");
						}
						collectStatus(path + " > " + key, valNode, summary);
					}
				} else {
					collectStatus(path + " > " + key, valNode, summary);
				}
			}

		} else if (node.isArray()) {
			ArrayNode arr = (ArrayNode) node;
			String section = getTopSectionName(path);

			if (arr.isEmpty()) {
				addStatus(summary, section, "[empty]");
			} else {
				for (int i = 0; i < arr.size(); i++) {
					collectStatus(path + "[" + i + "]", arr.get(i), summary);
				}
			}

		} else if (node.isValueNode()) {
			String section = getTopSectionName(path);
			String value = node.asText().trim();
			if (!value.isEmpty()) {
				addStatus(summary, section, value);
			}
		}
	}

	private void addStatus(Map<String, List<String>> summary, String section, String status) {
		if (status.length() > 32767) {
			System.out.println("⚠️ Truncating cell text, original length: " + status.length());
			status = status.substring(0, 32760) + "...(truncated)";
		}
		summary.computeIfAbsent(section, k -> new ArrayList<>()).add(status);
	}

	private String getTopSectionName(String path) {
		String[] parts = path.split(">");
		return parts.length >= 2 ? parts[1].trim() : path;
	}

	protected String truncateForExcel(String input) {
		if (input == null)
			return "";
		return input.length() > 32767 ? input.substring(0, 32760) + "...(truncated)" : input;
	}

	public static void writeToExcel(Map<String, String> data, String fileName, String sheetName) {
		try (Workbook workbook = new XSSFWorkbook()) {
			Sheet sheet = workbook.createSheet(sheetName);
			Row header = sheet.createRow(0);
			header.createCell(0).setCellValue("Label");
			header.createCell(1).setCellValue("Value");

			int rowNum = 1;
			for (Map.Entry<String, String> entry : data.entrySet()) {
				Row row = sheet.createRow(rowNum++);
				row.createCell(0).setCellValue(entry.getKey());
				row.createCell(1).setCellValue(entry.getValue());
			}

			sheet.autoSizeColumn(0);
			sheet.autoSizeColumn(1);

			try (FileOutputStream fos = new FileOutputStream(fileName)) {
				workbook.write(fos);
				System.out.println("Excel written: " + fileName);
			}
		} catch (IOException e) {
			System.err.println("Excel error: " + e.getMessage());
		}

	}

}
