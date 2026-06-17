/**
 * @typedef {Object} UserHealthProfile
 * @property {number} height_cm
 * @property {number} weight_kg
 * @property {string[]} allergies
 * @property {string[]} chronic_conditions
 */

/**
 * @typedef {Object} UserProfile
 * @property {string} uuid
 * @property {string} email
 * @property {string} first_name
 * @property {string} last_name
 * @property {string} gender
 * @property {string} date_of_birth
 * @property {UserHealthProfile} [health_profile]
 */

/**
 * @typedef {Object} UserRegisterResponse
 * @property {UserProfile} user
 * @property {string} access_token
 * @property {string} refresh_token
 * @property {number} expires_in
 */

/**
 * @typedef {Object} UserLoginResponse
 * @property {UserProfile} user
 * @property {string} access_token
 * @property {string} refresh_token
 * @property {number} expires_in
 */
export const AuthTypes = {};
