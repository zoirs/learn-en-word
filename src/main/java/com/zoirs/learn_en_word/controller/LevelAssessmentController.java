package com.zoirs.learn_en_word.controller;

import com.zoirs.learn_en_word.api.dto.skyeng.Meaning;
import com.zoirs.learn_en_word.service.DictionaryCacheService;
import com.zoirs.learn_en_word.service.InitialWordsService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/level-assessment")
@RequiredArgsConstructor
public class LevelAssessmentController {

    private static final Logger log = LoggerFactory.getLogger(LevelAssessmentController.class);
    private final DictionaryCacheService dictionaryCacheService;
    private final InitialWordsService initialWordsService;

    private static final int DEFAULT_ERROR_COUNT = 3;
    private static final int V2_WORD_COUNT_PER_LEVEL = 3;

    private static final Set<String> a1 = Set.of("dog", "water", "book", "chair", "pen", "apple", "school", "house", "run", "mother");
    private static final Set<String> a2 = Set.of("airport", "invite", "maybe", "homework", "job", "hungry", "holiday", "yesterday", "clean", "message");
    private static final Set<String> b1 = Set.of("advice", "career", "cancel", "customer", "explain", "prefer", "nervous", "borrow", "relationship", "almost");
    private static final Set<String> b2 = Set.of("efficient", "impact", "solution", "concern", "despite", "attempt", "policy", "reduce", "behaviour", "debate");
    private static final Set<String> c1 = Set.of("undermine", "coherent", "ambiguous", "nevertheless", "imply", "justify", "notion", "facilitate", "implement", "furthermore");
    private static final Set<String> c2 = Set.of("ubiquitous", "ephemeral", "idiosyncratic", "perfunctory", "obfuscate", "magnanimous", "fastidious", "equanimity", "circumspect", "intransigent");

    private static final List<Integer> a1Ids = List.of(185522, 192984, 113022, 40794, 134538, 226138, 1938, 103001, 196389, 47960);
    private static final List<Integer> a2Ids = List.of(218132, 27657, 162704, 159881, 145645, 45009, 194381, 236469, 66333, 96141);
    private static final List<Integer> b1Ids = List.of(188460, 87724, 55378, 5825, 158980, 191137, 71806, 202759, 32873, 87011);
    private static final List<Integer> b2Ids = List.of(61001, 81871, 227998, 146399, 184993, 112178, 156016, 16726, 187115, 151773);
    private static final List<Integer> c1Ids = List.of(24452, 62337, 19918, 122630, 104853, 36834, 36603, 190309, 134057, 144646);
    private static final List<Integer> c2Ids = List.of(181891, 30610, 31920, 13109, 138447, 207434, 77223, 175732, 151198, 183618);

    private static final List<Integer> initialWordIds = Stream.of(a1Ids, a2Ids, b1Ids, b2Ids, c1Ids, c2Ids)
            .flatMap(List::stream)
            .toList();

    private static final List<Integer> initialWordIdsV2 = Stream.of(a1Ids, a2Ids, b1Ids, b2Ids, c1Ids, c2Ids)
            .flatMap(ids -> ids.stream().limit(V2_WORD_COUNT_PER_LEVEL))
            .toList();

    // Native-learning keys; IDs match seed_vt_initial_words.sql (Integer.MAX_VALUE descending).
    private static final Map<String, List<Integer>> INITIAL_WORD_IDS_V3 = Map.ofEntries(
            Map.entry("en-de", List.of(
                    2147483647, 2147483646, 2147483645, 2147483644, 2147483643, 2147483642,
                    2147483641, 2147483640, 2147483639, 2147483638, 2147483637, 2147483636,
                    2147483635, 2147483634, 2147483633, 2147483632, 2147483631, 2147483630)),
            Map.entry("en-es", List.of(
                    2147483629, 2147483628, 2147483627, 2147483626, 2147483625, 2147483624,
                    2147483623, 2147483622, 2147483621, 2147483620, 2147483619, 2147483618,
                    2147483617, 2147483616, 2147483615, 2147483614, 2147483613, 2147483612)),
            Map.entry("en-fr", List.of(
                    2147483611, 2147483610, 2147483609, 2147483608, 2147483607, 2147483606,
                    2147483605, 2147483604, 2147483603, 2147483602, 2147483601, 2147483600,
                    2147483599, 2147483598, 2147483597, 2147483596, 2147483595, 2147483594)),
            Map.entry("en-ja", List.of(
                    2147483593, 2147483592, 2147483591, 2147483590, 2147483589, 2147483588,
                    2147483587, 2147483586, 2147483585, 2147483584, 2147483583, 2147483582,
                    2147483581, 2147483580, 2147483579, 2147483578, 2147483577, 2147483576)),
            Map.entry("en-ko", List.of(
                    2147483575, 2147483574, 2147483573, 2147483572, 2147483571, 2147483570,
                    2147483569, 2147483568, 2147483567, 2147483566, 2147483565, 2147483564,
                    2147483563, 2147483562, 2147483561, 2147483560, 2147483559, 2147483558)),
            Map.entry("en-ru", List.of(
                    2147483557, 2147483556, 2147483555, 2147483554, 2147483553, 2147483552,
                    2147483551, 2147483550, 2147483549, 2147483548, 2147483547, 2147483546,
                    2147483545, 2147483544, 2147483543, 2147483542, 2147483541, 2147483540)),
            Map.entry("de-en", List.of(
                    2147483539, 2147483538, 2147483537, 2147483536, 2147483535, 2147483534,
                    2147483533, 2147483532, 2147483531, 2147483530, 2147483529, 2147483528,
                    2147483527, 2147483526, 2147483525, 2147483524, 2147483523, 2147483522)),
            Map.entry("de-es", List.of(
                    2147483521, 2147483520, 2147483519, 2147483518, 2147483517, 2147483516,
                    2147483515, 2147483514, 2147483513, 2147483512, 2147483511, 2147483510,
                    2147483509, 2147483508, 2147483507, 2147483506, 2147483505, 2147483504)),
            Map.entry("de-fr", List.of(
                    2147483503, 2147483502, 2147483501, 2147483500, 2147483499, 2147483498,
                    2147483497, 2147483496, 2147483495, 2147483494, 2147483493, 2147483492,
                    2147483491, 2147483490, 2147483489, 2147483488, 2147483487, 2147483486)),
            Map.entry("de-ja", List.of(
                    2147483485, 2147483484, 2147483483, 2147483482, 2147483481, 2147483480,
                    2147483479, 2147483478, 2147483477, 2147483476, 2147483475, 2147483474,
                    2147483473, 2147483472, 2147483471, 2147483470, 2147483469, 2147483468)),
            Map.entry("de-ko", List.of(
                    2147483467, 2147483466, 2147483465, 2147483464, 2147483463, 2147483462,
                    2147483461, 2147483460, 2147483459, 2147483458, 2147483457, 2147483456,
                    2147483455, 2147483454, 2147483453, 2147483452, 2147483451, 2147483450)),
            Map.entry("de-ru", List.of(
                    2147483449, 2147483448, 2147483447, 2147483446, 2147483445, 2147483444,
                    2147483443, 2147483442, 2147483441, 2147483440, 2147483439, 2147483438,
                    2147483437, 2147483436, 2147483435, 2147483434, 2147483433, 2147483432)),
            Map.entry("es-en", List.of(
                    2147483431, 2147483430, 2147483429, 2147483428, 2147483427, 2147483426,
                    2147483425, 2147483424, 2147483423, 2147483422, 2147483421, 2147483420,
                    2147483419, 2147483418, 2147483417, 2147483416, 2147483415, 2147483414)),
            Map.entry("es-de", List.of(
                    2147483413, 2147483412, 2147483411, 2147483410, 2147483409, 2147483408,
                    2147483407, 2147483406, 2147483405, 2147483404, 2147483403, 2147483402,
                    2147483401, 2147483400, 2147483399, 2147483398, 2147483397, 2147483396)),
            Map.entry("es-fr", List.of(
                    2147483395, 2147483394, 2147483393, 2147483392, 2147483391, 2147483390,
                    2147483389, 2147483388, 2147483387, 2147483386, 2147483385, 2147483384,
                    2147483383, 2147483382, 2147483381, 2147483380, 2147483379, 2147483378)),
            Map.entry("es-ja", List.of(
                    2147483377, 2147483376, 2147483375, 2147483374, 2147483373, 2147483372,
                    2147483371, 2147483370, 2147483369, 2147483368, 2147483367, 2147483366,
                    2147483365, 2147483364, 2147483363, 2147483362, 2147483361, 2147483360)),
            Map.entry("es-ko", List.of(
                    2147483359, 2147483358, 2147483357, 2147483356, 2147483355, 2147483354,
                    2147483353, 2147483352, 2147483351, 2147483350, 2147483349, 2147483348,
                    2147483347, 2147483346, 2147483345, 2147483344, 2147483343, 2147483342)),
            Map.entry("es-ru", List.of(
                    2147483341, 2147483340, 2147483339, 2147483338, 2147483337, 2147483336,
                    2147483335, 2147483334, 2147483333, 2147483332, 2147483331, 2147483330,
                    2147483329, 2147483328, 2147483327, 2147483326, 2147483325, 2147483324)),
            Map.entry("fr-en", List.of(
                    2147483323, 2147483322, 2147483321, 2147483320, 2147483319, 2147483318,
                    2147483317, 2147483316, 2147483315, 2147483314, 2147483313, 2147483312,
                    2147483311, 2147483310, 2147483309, 2147483308, 2147483307, 2147483306)),
            Map.entry("fr-de", List.of(
                    2147483305, 2147483304, 2147483303, 2147483302, 2147483301, 2147483300,
                    2147483299, 2147483298, 2147483297, 2147483296, 2147483295, 2147483294,
                    2147483293, 2147483292, 2147483291, 2147483290, 2147483289, 2147483288)),
            Map.entry("fr-es", List.of(
                    2147483287, 2147483286, 2147483285, 2147483284, 2147483283, 2147483282,
                    2147483281, 2147483280, 2147483279, 2147483278, 2147483277, 2147483276,
                    2147483275, 2147483274, 2147483273, 2147483272, 2147483271, 2147483270)),
            Map.entry("fr-ja", List.of(
                    2147483269, 2147483268, 2147483267, 2147483266, 2147483265, 2147483264,
                    2147483263, 2147483262, 2147483261, 2147483260, 2147483259, 2147483258,
                    2147483257, 2147483256, 2147483255, 2147483254, 2147483253, 2147483252)),
            Map.entry("fr-ko", List.of(
                    2147483251, 2147483250, 2147483249, 2147483248, 2147483247, 2147483246,
                    2147483245, 2147483244, 2147483243, 2147483242, 2147483241, 2147483240,
                    2147483239, 2147483238, 2147483237, 2147483236, 2147483235, 2147483234)),
            Map.entry("fr-ru", List.of(
                    2147483233, 2147483232, 2147483231, 2147483230, 2147483229, 2147483228,
                    2147483227, 2147483226, 2147483225, 2147483224, 2147483223, 2147483222,
                    2147483221, 2147483220, 2147483219, 2147483218, 2147483217, 2147483216)),
            Map.entry("ja-en", List.of(
                    2147483215, 2147483214, 2147483213, 2147483212, 2147483211, 2147483210,
                    2147483209, 2147483208, 2147483207, 2147483206, 2147483205, 2147483204,
                    2147483203, 2147483202, 2147483201, 2147483200, 2147483199, 2147483198)),
            Map.entry("ja-de", List.of(
                    2147483197, 2147483196, 2147483195, 2147483194, 2147483193, 2147483192,
                    2147483191, 2147483190, 2147483189, 2147483188, 2147483187, 2147483186,
                    2147483185, 2147483184, 2147483183, 2147483182, 2147483181, 2147483180)),
            Map.entry("ja-es", List.of(
                    2147483179, 2147483178, 2147483177, 2147483176, 2147483175, 2147483174,
                    2147483173, 2147483172, 2147483171, 2147483170, 2147483169, 2147483168,
                    2147483167, 2147483166, 2147483165, 2147483164, 2147483163, 2147483162)),
            Map.entry("ja-fr", List.of(
                    2147483161, 2147483160, 2147483159, 2147483158, 2147483157, 2147483156,
                    2147483155, 2147483154, 2147483153, 2147483152, 2147483151, 2147483150,
                    2147483149, 2147483148, 2147483147, 2147483146, 2147483145, 2147483144)),
            Map.entry("ja-ko", List.of(
                    2147483143, 2147483142, 2147483141, 2147483140, 2147483139, 2147483138,
                    2147483137, 2147483136, 2147483135, 2147483134, 2147483133, 2147483132,
                    2147483131, 2147483130, 2147483129, 2147483128, 2147483127, 2147483126)),
            Map.entry("ja-ru", List.of(
                    2147483125, 2147483124, 2147483123, 2147483122, 2147483121, 2147483120,
                    2147483119, 2147483118, 2147483117, 2147483116, 2147483115, 2147483114,
                    2147483113, 2147483112, 2147483111, 2147483110, 2147483109, 2147483108)),
            Map.entry("ko-en", List.of(
                    2147483107, 2147483106, 2147483105, 2147483104, 2147483103, 2147483102,
                    2147483101, 2147483100, 2147483099, 2147483098, 2147483097, 2147483096,
                    2147483095, 2147483094, 2147483093, 2147483092, 2147483091, 2147483090)),
            Map.entry("ko-de", List.of(
                    2147483089, 2147483088, 2147483087, 2147483086, 2147483085, 2147483084,
                    2147483083, 2147483082, 2147483081, 2147483080, 2147483079, 2147483078,
                    2147483077, 2147483076, 2147483075, 2147483074, 2147483073, 2147483072)),
            Map.entry("ko-es", List.of(
                    2147483071, 2147483070, 2147483069, 2147483068, 2147483067, 2147483066,
                    2147483065, 2147483064, 2147483063, 2147483062, 2147483061, 2147483060,
                    2147483059, 2147483058, 2147483057, 2147483056, 2147483055, 2147483054)),
            Map.entry("ko-fr", List.of(
                    2147483053, 2147483052, 2147483051, 2147483050, 2147483049, 2147483048,
                    2147483047, 2147483046, 2147483045, 2147483044, 2147483043, 2147483042,
                    2147483041, 2147483040, 2147483039, 2147483038, 2147483037, 2147483036)),
            Map.entry("ko-ja", List.of(
                    2147483035, 2147483034, 2147483033, 2147483032, 2147483031, 2147483030,
                    2147483029, 2147483028, 2147483027, 2147483026, 2147483025, 2147483024,
                    2147483023, 2147483022, 2147483021, 2147483020, 2147483019, 2147483018)),
            Map.entry("ko-ru", List.of(
                    2147483017, 2147483016, 2147483015, 2147483014, 2147483013, 2147483012,
                    2147483011, 2147483010, 2147483009, 2147483008, 2147483007, 2147483006,
                    2147483005, 2147483004, 2147483003, 2147483002, 2147483001, 2147483000)),
            Map.entry("ru-de", List.of(
                    2147482999, 2147482998, 2147482997, 2147482996, 2147482995, 2147482994,
                    2147482993, 2147482992, 2147482991, 2147482990, 2147482989, 2147482988,
                    2147482987, 2147482986, 2147482985, 2147482984, 2147482983, 2147482982)),
            Map.entry("ru-es", List.of(
                    2147482981, 2147482980, 2147482979, 2147482978, 2147482977, 2147482976,
                    2147482975, 2147482974, 2147482973, 2147482972, 2147482971, 2147482970,
                    2147482969, 2147482968, 2147482967, 2147482966, 2147482965, 2147482964)),
            Map.entry("ru-fr", List.of(
                    2147482963, 2147482962, 2147482961, 2147482960, 2147482959, 2147482958,
                    2147482957, 2147482956, 2147482955, 2147482954, 2147482953, 2147482952,
                    2147482951, 2147482950, 2147482949, 2147482948, 2147482947, 2147482946)),
            Map.entry("ru-ja", List.of(
                    2147482945, 2147482944, 2147482943, 2147482942, 2147482941, 2147482940,
                    2147482939, 2147482938, 2147482937, 2147482936, 2147482935, 2147482934,
                    2147482933, 2147482932, 2147482931, 2147482930, 2147482929, 2147482928)),
            Map.entry("ru-ko", List.of(
                    2147482927, 2147482926, 2147482925, 2147482924, 2147482923, 2147482922,
                    2147482921, 2147482920, 2147482919, 2147482918, 2147482917, 2147482916,
                    2147482915, 2147482914, 2147482913, 2147482912, 2147482911, 2147482910)));

    //используется
    @GetMapping("/initial-words")
    public ResponseEntity<List<Meaning>> getWordSuggestions() {
        List<Integer> ids = initialWordIds;
        List<Meaning> meanings = dictionaryCacheService.getMeanings(ids);
        for (Meaning meaning : meanings) {
            if (a1.contains(meaning.getText())) {
                meaning.setDifficultyLevel(0);
            } else if (a2.contains(meaning.getText())) {
                meaning.setDifficultyLevel(1);
            } else if (b1.contains(meaning.getText())) {
                meaning.setDifficultyLevel(2);
            } else if (b2.contains(meaning.getText())) {
                meaning.setDifficultyLevel(3);
            } else if (c1.contains(meaning.getText())) {
                meaning.setDifficultyLevel(4);
            } else if (c2.contains(meaning.getText())) {
                meaning.setDifficultyLevel(5);
            }
        }
        return ResponseEntity.ok(meanings);
    }

    @GetMapping("/v2/initial-words")
    public ResponseEntity<InitialWordsResponse> getInitialWordsV2() {
        List<Meaning> meanings = dictionaryCacheService.getMeanings(initialWordIdsV2);
        for (Meaning meaning : meanings) {
            if (a1.contains(meaning.getText())) {
                meaning.setDifficultyLevel(0);
            } else if (a2.contains(meaning.getText())) {
                meaning.setDifficultyLevel(1);
            } else if (b1.contains(meaning.getText())) {
                meaning.setDifficultyLevel(2);
            } else if (b2.contains(meaning.getText())) {
                meaning.setDifficultyLevel(3);
            } else if (c1.contains(meaning.getText())) {
                meaning.setDifficultyLevel(4);
            } else if (c2.contains(meaning.getText())) {
                meaning.setDifficultyLevel(5);
            }
        }
        return ResponseEntity.ok(new InitialWordsResponse(meanings, DEFAULT_ERROR_COUNT));
    }

    @GetMapping("/v3/initial-words")
    @Operation(summary = "Get initial words for a language pair", description =
            "Two-letter language_native and language_learning codes: en, de, es, fr, ja, ko, ru. "
                    + "Languages must differ. ru/en returns the v2 result; other pairs load preset VtMeaning records.")
    public ResponseEntity<InitialWordsResponse> getInitialWordsV3(
            @RequestParam("language_native") String nativeLanguage,
            @RequestParam("language_learning") String learningLanguage) {
        initialWordsService.validateLanguages(nativeLanguage, learningLanguage);
        if (initialWordsService.isLegacyPair(nativeLanguage, learningLanguage)) {
            return getInitialWordsV2();
        }
        return ResponseEntity.ok(new InitialWordsResponse(
                initialWordsService.getWords(
                        INITIAL_WORD_IDS_V3.get(initialWordsService.languagePair(nativeLanguage, learningLanguage)),
                        nativeLanguage, learningLanguage), DEFAULT_ERROR_COUNT));
    }

    public record InitialWordsResponse(List<Meaning> words, int errorCount) {
    }
}
