/**
 * @typedef {Object} SymptomCheckerIdentified
 * @property {string} name
 * @property {string} icd10
 */

/**
 * @typedef {Object} SymptomCheckerDifferential
 * @property {string} condition
 * @property {string} probability
 * @property {string} icd10
 */

/**
 * @typedef {Object} SymptomCheckerAnalyzeResponse
 * @property {string} check_id
 * @property {string} text
 * @property {string} urgency
 * @property {string} [urgency_reason]
 * @property {SymptomCheckerIdentified[]} symptoms_identified
 * @property {SymptomCheckerDifferential[]} differential_diagnoses
 * @property {string} advice
 * @property {string} when_to_seek_care
 * @property {string} disclaimer
 * @property {string} response_language
 */
export const SymptomTypes = {};
