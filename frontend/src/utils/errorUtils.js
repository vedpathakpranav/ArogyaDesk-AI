const RAW_TECH_PATTERN =
  /<!doctype|<html|java\.lang\.|stacktrace|exception:|generativelanguage\.googleapis\.com|\{\s*"error"\s*:/i;

/**
 * Converts Axios/API errors into safe, patient-friendly messages without exposing raw stack traces or provider payloads.
 */
export function getFriendlyErrorMessage(err, fallbackMessage) {
  const status = err?.response?.status;
  const serverMessage = err?.response?.data?.message;

  if (typeof serverMessage === 'string' && serverMessage.trim().length > 0) {
    const trimmed = serverMessage.trim();
    if (!RAW_TECH_PATTERN.test(trimmed) && trimmed.length <= 280) {
      return trimmed;
    }
  }

  if (!err?.response) {
    return 'Unable to reach the ArogyaDesk server right now. Please check your connection and try again.';
  }

  if (status === 502 || status === 503 || status === 504) {
    return fallbackMessage;
  }

  if (status === 429) {
    return 'The AI service is currently busy. Please wait a few moments and try again.';
  }

  if (status >= 500) {
    return fallbackMessage || 'Something went wrong on the server. Please try again shortly.';
  }

  return fallbackMessage;
}
