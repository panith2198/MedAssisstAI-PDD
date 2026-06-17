/**
 * @typedef {Object} LabBiomarkerStatusResponse
 * @property {string} name
 * @property {number} [value]
 * @property {string} [unit]
 * @property {string} [status]
 * @property {string} [flag]
 */

/**
 * @typedef {Object} LabReportAiAnalysis
 * @property {string[]} key_findings
 * @property {string[]} recommendations
 */

/**
 * @typedef {Object} LabReportAnomaly
 * @property {string} marker
 * @property {string} finding
 * @property {string} severity
 */

/**
 * @typedef {Object} LabReportStatusResponse
 * @property {string} status
 * @property {string} report_id
 * @property {LabBiomarkerStatusResponse[]} biomarkers
 * @property {string} [summary]
 * @property {LabReportAiAnalysis} [ai_analysis]
 * @property {LabReportAnomaly[]} anomalies
 */
export const LabTypes = {};
