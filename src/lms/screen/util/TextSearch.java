package lms.screen.util;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * So khớp và gợi ý văn bản khi tìm kiếm: không phân biệt hoa/thường, không phân biệt dấu tiếng Việt
 * ("ta quang buu" khớp "Tạ Quang Bửu") và cho phép gõ các từ theo thứ tự bất kỳ.
 */
public final class TextSearch {
	private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
	private static final Pattern SPACES = Pattern.compile("\\s+");

	private TextSearch() {
	}

	/** Chuẩn hóa: bỏ dấu, đ → d, chữ thường, gộp khoảng trắng. null trả về chuỗi rỗng. */
	public static String normalize(String text) {
		if (text == null) {
			return "";
		}
		String s = Normalizer.normalize(text, Normalizer.Form.NFD);
		s = DIACRITICS.matcher(s).replaceAll("").replace('đ', 'd').replace('Đ', 'D');
		return SPACES.matcher(s.toLowerCase(Locale.ROOT).trim()).replaceAll(" ");
	}

	/**
	 * Văn bản khớp từ khóa khi chứa đủ mọi từ của từ khóa (sau chuẩn hóa). Từ khóa rỗng khớp mọi văn bản.
	 */
	public static boolean matches(String text, String keyword) {
		String kw = normalize(keyword);
		if (kw.isEmpty()) {
			return true;
		}
		String normalizedText = normalize(text);
		for (String token : kw.split(" ")) {
			if (!normalizedText.contains(token)) {
				return false;
			}
		}
		return true;
	}

	/** Khớp nếu bất kỳ trường nào trong {@code fields} khớp từ khóa. */
	public static boolean matchesAny(String keyword, String... fields) {
		if (normalize(keyword).isEmpty()) {
			return true;
		}
		for (String field : fields) {
			if (matches(field, keyword)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Gợi ý từ danh sách ứng viên cho từ khóa đang gõ. Thứ tự ưu tiên: bắt đầu bằng từ khóa, có một từ bắt đầu
	 * bằng từ khóa, rồi mới đến chứa từ khóa. Bỏ trùng (theo dạng chuẩn hóa) và bỏ ứng viên giống hệt từ khóa.
	 */
	public static List<String> suggest(Stream<String> candidates, String keyword, int limit) {
		String kw = normalize(keyword);
		if (kw.isEmpty()) {
			return List.of();
		}
		List<String> startsWith = new ArrayList<>();
		List<String> wordStartsWith = new ArrayList<>();
		List<String> contains = new ArrayList<>();
		Set<String> seen = new HashSet<>();

		candidates.forEach(candidate -> {
			String n = normalize(candidate);
			if (n.isEmpty() || n.equals(kw) || !seen.add(n) || !matches(candidate, kw)) {
				return;
			}
			if (n.startsWith(kw)) {
				startsWith.add(candidate);
			} else if (n.contains(" " + kw)) {
				wordStartsWith.add(candidate);
			} else {
				contains.add(candidate);
			}
		});

		List<String> result = new ArrayList<>(startsWith);
		result.addAll(wordStartsWith);
		result.addAll(contains);
		return result.size() > limit ? new ArrayList<>(result.subList(0, limit)) : result;
	}
}
