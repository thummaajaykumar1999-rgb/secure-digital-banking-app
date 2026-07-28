const message = document.getElementById("message");

function showMessage(text, type = "error") {
  message.textContent = text;
  message.className = `message ${type}`;
}

async function submitJson(url, body) {
  const response = await fetch(url, {
    method: "POST",
    headers: {"Content-Type": "application/json"},
    body: JSON.stringify(body)
  });
  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.message || "Request failed");
  return data;
}

function saveSession(data) {
  sessionStorage.setItem("accessToken", data.accessToken);
  window.location.replace("/");
}

document.getElementById("loginForm")?.addEventListener("submit", async event => {
  event.preventDefault();
  try {
    const data = await submitJson("/api/auth/login", {
      email: document.getElementById("email").value,
      password: document.getElementById("password").value
    });
    saveSession(data);
  } catch (error) {
    showMessage(error.message);
  }
});

document.getElementById("registerForm")?.addEventListener("submit", async event => {
  event.preventDefault();
  try {
    const data = await submitJson("/api/auth/register", {
      fullName: document.getElementById("fullName").value,
      email: document.getElementById("email").value,
      password: document.getElementById("password").value
    });
    saveSession(data);
  } catch (error) {
    showMessage(error.message);
  }
});
