function getCookie(name) {
  const match = document.cookie.match(new RegExp("(^| )" + name + "=([^;]+)"));
  return match ? decodeURIComponent(match[2]) : null;
}

function withCsrf(headers) {
  const token = getCookie("XSRF-TOKEN");
  if (token) {
    headers.set("X-XSRF-TOKEN", token);
  }
}

async function apiFetch(url, options = {}) {
  const headers = new Headers(options.headers || {});
  withCsrf(headers);
  return fetch(url, {
    credentials: "include",
    ...options,
    headers,
  });
}

window.apiFetch = apiFetch;
