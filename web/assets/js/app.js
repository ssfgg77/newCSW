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
  const response = await fetch(url, {
    credentials: "include",
    ...options,
    headers,
  });
  if (response.status === 401) {
    window.location.href = "/login.html";
  }
  return response;
}

window.apiFetch = apiFetch;

window.logout = async function logout() {
  await apiFetch("/logout", { method: "POST" });
  window.location.href = "/login.html";
};
