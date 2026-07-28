const token = sessionStorage.getItem("accessToken");
if (!token) window.location.replace("/login.html");

const accountsContainer = document.getElementById("accounts");
const accountSelect = document.getElementById("fromAccountId");
const transactionContainer = document.getElementById("transactions");
const message = document.getElementById("message");

function showMessage(text, type = "success") {
  message.textContent = text;
  message.className = `message ${type}`;
}

function currency(amount, code) {
  return new Intl.NumberFormat("en-US", {style: "currency", currency: code}).format(amount);
}

async function api(path, options = {}) {
  const response = await fetch(path, {
    ...options,
    headers: {
      "Authorization": `Bearer ${token}`,
      "Content-Type": "application/json",
      ...(options.headers || {})
    }
  });
  if (response.status === 401) {
    sessionStorage.clear();
    window.location.replace("/login.html");
    return;
  }
  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.message || "Request failed");
  return data;
}

async function loadProfile() {
  const profile = await api("/api/profile");
  document.getElementById("welcomeText").textContent = `Welcome, ${profile.fullName}`;
}

async function loadAccounts() {
  const accounts = await api("/api/accounts");
  accountsContainer.innerHTML = "";
  accountSelect.innerHTML = "";
  for (const account of accounts) {
    const card = document.createElement("article");
    card.className = "account-card";
    card.innerHTML = `
      <h3>${escapeHtml(account.accountName)}</h3>
      <div class="account-number">${escapeHtml(account.accountNumber)}</div>
      <div class="balance">${currency(account.balance, account.currency)}</div>
      <div class="muted">${escapeHtml(account.status)}</div>`;
    card.addEventListener("click", () => loadTransactions(account.id));
    accountsContainer.appendChild(card);

    const option = document.createElement("option");
    option.value = account.id;
    option.textContent = `${account.accountName} — ${account.accountNumber}`;
    accountSelect.appendChild(option);
  }
  if (accounts[0]) await loadTransactions(accounts[0].id);
}

async function loadTransactions(accountId) {
  const details = await api(`/api/accounts/${accountId}`);
  if (!details.transactions.length) {
    transactionContainer.className = "transactions empty";
    transactionContainer.textContent = "No transactions yet.";
    return;
  }
  transactionContainer.className = "transactions";
  transactionContainer.innerHTML = `
    <table>
      <thead><tr><th>Date</th><th>Description</th><th>Reference</th><th>Amount</th><th>Balance</th></tr></thead>
      <tbody>${details.transactions.map(t => `
        <tr>
          <td>${new Date(t.createdAt).toLocaleString()}</td>
          <td>${escapeHtml(t.description)}</td>
          <td>${escapeHtml(t.reference)}</td>
          <td class="${t.amount >= 0 ? "amount-positive" : "amount-negative"}">${currency(t.amount, t.currency)}</td>
          <td>${currency(t.balanceAfter, t.currency)}</td>
        </tr>`).join("")}
      </tbody>
    </table>`;
}

document.getElementById("transferForm").addEventListener("submit", async event => {
  event.preventDefault();
  try {
    const response = await api("/api/transfers", {
      method: "POST",
      headers: {"Idempotency-Key": crypto.randomUUID()},
      body: JSON.stringify({
        fromAccountId: Number(accountSelect.value),
        toAccountNumber: document.getElementById("toAccountNumber").value.trim(),
        amount: Number(document.getElementById("amount").value),
        description: document.getElementById("description").value.trim()
      })
    });
    showMessage(`Transfer completed. Reference: ${response.transferId}`);
    event.target.reset();
    await loadAccounts();
  } catch (error) {
    showMessage(error.message, "error");
  }
});

document.getElementById("refreshButton").addEventListener("click", loadAccounts);
document.getElementById("logoutButton").addEventListener("click", () => {
  sessionStorage.clear();
  window.location.replace("/login.html");
});

function escapeHtml(value) {
  return String(value).replace(/[&<>"']/g, ch => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;"
  })[ch]);
}

Promise.all([loadProfile(), loadAccounts()]).catch(error => showMessage(error.message, "error"));
