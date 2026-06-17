/**
 * @typedef {Object} ChatMessageSource
 * @property {string} title
 * @property {string} chunk_id
 */

/**
 * @typedef {Object} ChatMessageResponseV2
 * @property {string} message_id
 * @property {string} role
 * @property {string} content
 * @property {ChatMessageSource[]} [sources]
 */

/**
 * @typedef {Object} ConversationMessageItem
 * @property {string} message_id
 * @property {string} role
 * @property {string} content
 * @property {string} language
 * @property {string} created_at
 */

/**
 * @typedef {Object} ConversationMessageHistoryResponse
 * @property {ConversationMessageItem[]} messages
 * @property {number} total
 */
export const ChatTypes = {};
