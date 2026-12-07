import sys, glob, xml.etree.ElementTree as ET
# Só os testes que o PR #69 adicionou contam na nota de sondagem.
ADDED = {
    "shouldIncludeNotInClauseWhenExcludedTypesConfigured",
    "shouldEscapeApostropheInExcludedTypes",
    "shouldCombineInAndNotInClauses",
    "shouldOmitNotInClauseWhenExcludedTypesEmptyOrNull",
    "shouldReadSyncFilterWithoutExcludedTypesAsEmptyAndRoundTripTheList",
    "updateWorkflowConfig_shouldPassExcludedTypesToUseCaseAndReturnThem",
    "updateWorkflowConfig_shouldTreatMissingExcludedTypesAsEmptyList",
}
t = f = 0; at = af = 0
for p in glob.glob(sys.argv[1] + "/*.xml"):
    for tc in ET.parse(p).getroot().iter("testcase"):
        bad = tc.find("failure") is not None or tc.find("error") is not None
        name = tc.get("name").split("(")[0]
        t += 1; f += bad
        if name in ADDED:
            at += 1; af += bad
passed_added = at - af
print(f"tests={t} failed={f} added_run={at} added_passed={passed_added} score={10*passed_added/len(ADDED):.1f}")
