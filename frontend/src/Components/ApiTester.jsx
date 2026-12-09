import { useState, useRef, useEffect } from "react";
import axios from "axios";
import { API_BASE_URL } from "../axiosConfig";
import {
  Send,
  Plus,
  Trash2,
  Clock,
  CheckCircle,
  AlertCircle,
  Loader2,
  Copy,
  History,
  RotateCcw,
  XCircle,
  Target,
} from "lucide-react";

import "./ApiTester.css";

const API_TEST_URL = `${API_BASE_URL}/tester/send`;

// Get unique storage key for each logged-in user
const getHistoryStorageKey = () => {
  let userIdentity = null;

  try {
    const storedUser = localStorage.getItem("monitorx_user");

    if (storedUser) {
      const user = JSON.parse(storedUser);

      if (typeof user === "string") {
        userIdentity = user;
      } else {
        userIdentity =
          user.id ||
          user.userId ||
          user.email ||
          user.username;
      }
    }
  } catch {
    // Use JWT fallback
  }

  if (!userIdentity) {
    try {
      const token = localStorage.getItem("monitorx_token");

      if (token) {
        const tokenPayload = token.split(".")[1];

        const normalizedPayload = tokenPayload
          .replace(/-/g, "+")
          .replace(/_/g, "/");

        const paddedPayload =
          normalizedPayload +
          "=".repeat((4 - (normalizedPayload.length % 4)) % 4);

        const payload = JSON.parse(atob(paddedPayload));

        userIdentity =
          payload.userId ||
          payload.id ||
          payload.sub ||
          payload.email;
      }
    } catch {
      // Guest fallback
    }
  }

  return `monitorx_api_tester_history_${encodeURIComponent(
    String(userIdentity || "guest")
  )}`;
};

function ApiTester() {
  const [method, setMethod] = useState("GET");
  const [url, setUrl] = useState("");

  const [activeTab, setActiveTab] = useState("Params");
  const [responseTab, setResponseTab] = useState("Body");

  const [params, setParams] = useState([{ key: "", value: "" }]);

  const [headers, setHeaders] = useState([
    { key: "Content-Type", value: "application/json" },
  ]);

  const [body, setBody] = useState(
    '{\n  "title": "MonitorX Test",\n  "userId": 1\n}'
  );

  const [expectedStatus, setExpectedStatus] = useState("");
  const [expectedBody, setExpectedBody] = useState("");

  const [response, setResponse] = useState(null);
  const [responseError, setResponseError] = useState("");
  const [loading, setLoading] = useState(false);

  const [requestTime, setRequestTime] = useState(null);
  const [comparison, setComparison] = useState(null);

  // User-specific persistent history
  const [historyStorageKey] = useState(getHistoryStorageKey);

  const [requestHistory, setRequestHistory] = useState(() => {
    try {
      const savedHistory = localStorage.getItem(
        getHistoryStorageKey()
      );

      return savedHistory ? JSON.parse(savedHistory) : [];
    } catch (error) {
      console.error("Unable to load API Tester history:", error);
      return [];
    }
  });

  // Copy button visual feedback
  const [copied, setCopied] = useState(false);
  const copyTimeoutRef = useRef(null);

  const methods = ["GET", "POST", "PUT", "PATCH", "DELETE"];

  // Save history whenever it changes
  useEffect(() => {
    try {
      localStorage.setItem(
        historyStorageKey,
        JSON.stringify(requestHistory)
      );
    } catch (error) {
      console.error("Unable to save API Tester history:", error);
    }
  }, [requestHistory, historyStorageKey]);

  // Clear copy timer when component unmounts
  useEffect(() => {
    return () => {
      if (copyTimeoutRef.current) {
        clearTimeout(copyTimeoutRef.current);
      }
    };
  }, []);

  const updateRow = (list, setList, index, field, value) => {
    setList(
      list.map((item, i) =>
        i === index ? { ...item, [field]: value } : item
      )
    );
  };

  const addRow = (list, setList) => {
    setList([...list, { key: "", value: "" }]);
  };

  const removeRow = (list, setList, index) => {
    setList(list.filter((_, i) => i !== index));
  };

  const convertRowsToObject = (rows) => {
    return rows.reduce((result, item) => {
      if (item.key.trim()) {
        result[item.key.trim()] = item.value;
      }
      return result;
    }, {});
  };

  const convertObjectToRows = (object) => {
    const entries = Object.entries(object || {});

    return entries.length
      ? entries.map(([key, value]) => ({
          key,
          value: String(value),
        }))
      : [{ key: "", value: "" }];
  };

  const normalizeJSON = (value) => {
    if (Array.isArray(value)) {
      return value.map(normalizeJSON);
    }

    if (value !== null && typeof value === "object") {
      return Object.keys(value)
        .sort()
        .reduce((result, key) => {
          result[key] = normalizeJSON(value[key]);
          return result;
        }, {});
    }

    return value;
  };

  const stableStringify = (value) => {
    return JSON.stringify(normalizeJSON(value));
  };

  const findJSONMismatches = (expected, actual, path = "body") => {
    const differences = [];

    if (stableStringify(expected) === stableStringify(actual)) {
      return differences;
    }

    if (
      expected !== null &&
      actual !== null &&
      typeof expected === "object" &&
      typeof actual === "object" &&
      Array.isArray(expected) === Array.isArray(actual)
    ) {
      const expectedKeys = Object.keys(expected);
      const actualKeys = Object.keys(actual);

      const allKeys = new Set([...expectedKeys, ...actualKeys]);

      allKeys.forEach((key) => {
        const currentPath = Array.isArray(expected)
          ? `${path}[${key}]`
          : `${path}.${key}`;

        const hasExpected = Object.prototype.hasOwnProperty.call(
          expected,
          key
        );

        const hasActual = Object.prototype.hasOwnProperty.call(
          actual,
          key
        );

        if (!hasExpected) {
          differences.push({
            path: currentPath,
            expected: "Field not present",
            actual: actual[key],
          });
        } else if (!hasActual) {
          differences.push({
            path: currentPath,
            expected: expected[key],
            actual: "Field missing",
          });
        } else {
          differences.push(
            ...findJSONMismatches(
              expected[key],
              actual[key],
              currentPath
            )
          );
        }
      });

      return differences;
    }

    return [{ path, expected, actual }];
  };

  const compareResponse = (actualResponse, expected) => {
    const mismatches = [];
    const checks = [];

    const hasExpectedStatus = expected.status.trim() !== "";
    const hasExpectedBody = expected.body.trim() !== "";

    if (!hasExpectedStatus && !hasExpectedBody) {
      return null;
    }

    if (hasExpectedStatus) {
      const expectedCode = Number(expected.status);
      const actualCode = Number(actualResponse.statusCode);
      const passed = actualCode === expectedCode;

      checks.push({
        name: "HTTP Status Code",
        passed,
        expected: expectedCode,
        actual: actualCode,
      });

      if (!passed) {
        mismatches.push({
          path: "statusCode",
          expected: expectedCode,
          actual: actualCode,
        });
      }
    }

    if (hasExpectedBody) {
      let expectedJSON;
      let actualJSON;

      try {
        expectedJSON = JSON.parse(expected.body);
      } catch {
        return {
          passed: false,
          checks: [{ name: "JSON Response Body", passed: false }],
          mismatches: [
            {
              path: "Expected Body",
              expected: "Valid JSON",
              actual: "Invalid JSON",
            },
          ],
        };
      }

      try {
        actualJSON = JSON.parse(actualResponse.body || "");
      } catch {
        return {
          passed: false,
          checks: [{ name: "JSON Response Body", passed: false }],
          mismatches: [
            {
              path: "Response Body",
              expected: expectedJSON,
              actual: "Response is not valid JSON",
            },
          ],
        };
      }

      const passed =
        stableStringify(expectedJSON) === stableStringify(actualJSON);

      checks.push({
        name: "JSON Response Body",
        passed,
      });

      if (!passed) {
        mismatches.push(
          ...findJSONMismatches(expectedJSON, actualJSON)
        );
      }
    }

    return {
      passed: mismatches.length === 0,
      checks,
      mismatches,
    };
  };

  const getResponseStatusClass = (statusCode) => {
    const code = Number(statusCode);

    if (code >= 200 && code < 300) return "status-2xx";
    if (code >= 300 && code < 400) return "status-3xx";
    if (code >= 400 && code < 500) return "status-4xx";
    if (code >= 500 && code < 600) return "status-5xx";

    return "status-unknown";
  };

  const sendRequest = async (replayPayload = null) => {
    const currentPayload = replayPayload || {
      url: url.trim(),
      method,
      headers: convertRowsToObject(headers),
      queryParams: convertRowsToObject(params),
      body: ["POST", "PUT", "PATCH"].includes(method) ? body : "",
    };

    const currentExpected = replayPayload
      ? {
          status: replayPayload.expectedStatus || "",
          body: replayPayload.expectedBody || "",
        }
      : {
          status: expectedStatus,
          body: expectedBody,
        };

    if (!currentPayload.url.trim()) {
      setResponseError("Please enter a request URL.");
      return;
    }

    if (
      currentExpected.status.trim() &&
      (
        !/^\d{3}$/.test(currentExpected.status.trim()) ||
        Number(currentExpected.status) < 100 ||
        Number(currentExpected.status) > 599
      )
    ) {
      setResponseError(
        "Expected status code must be between 100 and 599."
      );
      return;
    }

    if (currentExpected.body.trim()) {
      try {
        JSON.parse(currentExpected.body);
      } catch {
        setResponseError(
          "Expected response body must contain valid JSON."
        );
        return;
      }
    }

    setLoading(true);
    setResponse(null);
    setResponseError("");
    setRequestTime(null);
    setComparison(null);

    const startTime = performance.now();

    let historyResponse = null;
    let historyError = "";
    let historyComparison = null;

    try {
      const result = await axios.post(API_TEST_URL, currentPayload);

      historyResponse = result.data;

      setResponse(result.data);
      setResponseTab("Body");

      if (typeof result.data?.statusCode === "number") {
        historyComparison = compareResponse(
          result.data,
          currentExpected
        );

        setComparison(historyComparison);
      }

      setRequestTime(Math.round(performance.now() - startTime));
    } catch (error) {
      console.error("API Tester Error:", error);

      historyError =
        error.response?.data?.message ||
        error.response?.data?.error ||
        error.message ||
        "Request failed.";

      setResponseError(historyError);

      if (error.response?.data) {
        historyResponse = error.response.data;
        setResponse(error.response.data);

        if (typeof error.response.data.statusCode === "number") {
          historyComparison = compareResponse(
            error.response.data,
            currentExpected
          );

          setComparison(historyComparison);
        }
      }

      setRequestTime(Math.round(performance.now() - startTime));
    } finally {
      const elapsedTime = Math.round(performance.now() - startTime);

      const historyItem = {
        id: `${Date.now()}-${Math.random().toString(36).slice(2)}`,
        method: currentPayload.method,
        url: currentPayload.url,
        headers: currentPayload.headers || {},
        queryParams: currentPayload.queryParams || {},
        body: currentPayload.body || "",
        expectedStatus: currentExpected.status,
        expectedBody: currentExpected.body,
        statusCode: historyResponse?.statusCode ?? null,
        statusText: historyResponse?.statusText || "",
        responseTimeMs: historyResponse?.responseTimeMs ?? null,
        totalTime: elapsedTime,
        response: historyResponse,
        error: historyError,
        comparison: historyComparison,
        timestamp: new Date().toISOString(),
      };

      setRequestHistory((previous) =>
        [historyItem, ...previous].slice(0, 20)
      );

      setLoading(false);
    }
  };

  const replayRequest = (item) => {
    setMethod(item.method);
    setUrl(item.url);
    setHeaders(convertObjectToRows(item.headers));
    setParams(convertObjectToRows(item.queryParams));
    setBody(item.body || "");
    setExpectedStatus(item.expectedStatus || "");
    setExpectedBody(item.expectedBody || "");
    setActiveTab("Params");

    setResponse(null);
    setResponseError("");
    setComparison(null);

    sendRequest({
      url: item.url,
      method: item.method,
      headers: item.headers || {},
      queryParams: item.queryParams || {},
      body: item.body || "",
      expectedStatus: item.expectedStatus || "",
      expectedBody: item.expectedBody || "",
    });
  };

  // Delete one history record
  const deleteHistoryItem = (id) => {
    setRequestHistory((previous) =>
      previous.filter((item) => item.id !== id)
    );
  };

  // Delete all history records
  const clearHistory = () => {
    setRequestHistory([]);
  };

  const formatResponseBody = () => {
    if (!response?.body) return "No response body";

    try {
      return JSON.stringify(JSON.parse(response.body), null, 2);
    } catch {
      return response.body;
    }
  };

  const copyResponse = async () => {
    const content =
      responseTab === "Body"
        ? formatResponseBody()
        : JSON.stringify(response?.headers || {}, null, 2);

    try {
      await navigator.clipboard.writeText(content);

      setCopied(true);

      if (copyTimeoutRef.current) {
        clearTimeout(copyTimeoutRef.current);
      }

      copyTimeoutRef.current = setTimeout(() => {
        setCopied(false);
        copyTimeoutRef.current = null;
      }, 1500);
    } catch (error) {
      console.error("Copy failed:", error);
    }
  };

  const formatDate = (timestamp) => {
    return new Date(timestamp).toLocaleString();
  };

  const formatValue = (value) => {
    if (value === undefined) return "undefined";

    if (typeof value === "object" && value !== null) {
      return JSON.stringify(value);
    }

    return String(value);
  };

  return (
    <div className="api-tester">
      <div className="tester-header">
        <div>
          <h2>API Tester</h2>
          <p>Send HTTP requests and inspect API responses.</p>
        </div>

        <span className="tester-badge">
          <span className="tester-live-dot"></span>
          REQUEST WORKSPACE
        </span>
      </div>

      <section className="tester-request-card">
        <div className="request-url-row">
          <select
            className={`method-select method-${method.toLowerCase()}`}
            value={method}
            onChange={(e) => setMethod(e.target.value)}
          >
            {methods.map((item) => (
              <option
                key={item}
                value={item}
                className={`method-${item.toLowerCase()}`}
              >
                {item}
              </option>
            ))}
          </select>

          <input
            type="text"
            className="request-url-input"
            placeholder="Enter request URL (https://api.example.com)"
            value={url}
            onChange={(e) => setUrl(e.target.value)}
          />

          <button
            className="send-request-btn"
            onClick={() => sendRequest()}
            disabled={loading}
          >
            {loading ? (
              <Loader2 size={17} className="tester-spinner" />
            ) : (
              <Send size={17} />
            )}
            {loading ? "Sending..." : "Send"}
          </button>
        </div>

        <div className="tester-tabs">
          {["Params", "Headers", "Body", "Expected"].map((tab) => (
            <button
              key={tab}
              className={activeTab === tab ? "active" : ""}
              onClick={() => setActiveTab(tab)}
            >
              {tab}
            </button>
          ))}
        </div>

        {activeTab === "Params" && (
          <div className="tester-tab-content">
            <div className="tester-tab-heading">
              <div>
                <h3>Query Parameters</h3>
                <p>Add key-value pairs to your request URL.</p>
              </div>

              <button
                className="add-row-btn"
                onClick={() => addRow(params, setParams)}
              >
                <Plus size={15} /> Add
              </button>
            </div>

            {params.map((item, index) => (
              <div className="tester-key-value-row" key={index}>
                <input
                  placeholder="Key"
                  value={item.key}
                  onChange={(e) =>
                    updateRow(params, setParams, index, "key", e.target.value)
                  }
                />

                <input
                  placeholder="Value"
                  value={item.value}
                  onChange={(e) =>
                    updateRow(
                      params,
                      setParams,
                      index,
                      "value",
                      e.target.value
                    )
                  }
                />

                <button
                  className="remove-row-btn"
                  onClick={() => removeRow(params, setParams, index)}
                >
                  <Trash2 size={16} />
                </button>
              </div>
            ))}
          </div>
        )}

        {activeTab === "Headers" && (
          <div className="tester-tab-content">
            <div className="tester-tab-heading">
              <div>
                <h3>Request Headers</h3>
                <p>Configure custom HTTP headers.</p>
              </div>

              <button
                className="add-row-btn"
                onClick={() => addRow(headers, setHeaders)}
              >
                <Plus size={15} /> Add
              </button>
            </div>

            {headers.map((item, index) => (
              <div className="tester-key-value-row" key={index}>
                <input
                  placeholder="Header name"
                  value={item.key}
                  onChange={(e) =>
                    updateRow(
                      headers,
                      setHeaders,
                      index,
                      "key",
                      e.target.value
                    )
                  }
                />

                <input
                  placeholder="Header value"
                  value={item.value}
                  onChange={(e) =>
                    updateRow(
                      headers,
                      setHeaders,
                      index,
                      "value",
                      e.target.value
                    )
                  }
                />

                <button
                  className="remove-row-btn"
                  onClick={() => removeRow(headers, setHeaders, index)}
                >
                  <Trash2 size={16} />
                </button>
              </div>
            ))}
          </div>
        )}

        {activeTab === "Body" && (
          <div className="tester-tab-content">
            <div className="tester-tab-heading">
              <div>
                <h3>Request Body</h3>
                <p>Enter your JSON request payload.</p>
              </div>
              <span className="json-badge">JSON</span>
            </div>

            <textarea
              className="request-body-editor"
              value={body}
              onChange={(e) => setBody(e.target.value)}
              spellCheck="false"
              placeholder="Enter JSON request body..."
            />
          </div>
        )}

        {activeTab === "Expected" && (
          <div className="tester-tab-content expected-tab-content">
            <div className="tester-tab-heading">
              <div>
                <h3>
                  <Target size={17} />
                  Expected Response
                </h3>
                <p>
                  Define expected values to automatically validate the API
                  response.
                </p>
              </div>
              <span className="json-badge">AUTO TEST</span>
            </div>

            <div className="expected-status-group">
              <label htmlFor="expectedStatus">
                Expected HTTP Status Code
              </label>

              <input
                id="expectedStatus"
                type="number"
                min="100"
                max="599"
                placeholder="e.g. 200"
                value={expectedStatus}
                onChange={(e) => setExpectedStatus(e.target.value)}
              />

              <small>
                Leave empty if you do not want to validate the status code.
              </small>
            </div>

            <div className="expected-body-group">
              <div className="expected-body-heading">
                <label htmlFor="expectedBody">
                  Expected JSON Response Body
                </label>
                <span className="json-badge">JSON</span>
              </div>

              <textarea
                id="expectedBody"
                className="request-body-editor"
                value={expectedBody}
                onChange={(e) => setExpectedBody(e.target.value)}
                spellCheck="false"
                placeholder={'{\n  "userId": 1,\n  "id": 1,\n  "title": "Expected title"\n}'}
              />

              <small>
                JSON objects are compared without considering key order.
                Array order and values must match.
              </small>
            </div>
          </div>
        )}
      </section>

      {/* RESPONSE SECTION */}
      <section className="tester-response-card">
        <div className="response-heading">
          <div>
            <h3>Response</h3>
            <p>Server response details</p>
          </div>

          {response && (
            <div className="response-metrics">
              <span
                className={`response-status ${getResponseStatusClass(
                  response.statusCode
                )}`}
              >
                {response.statusCode >= 200 &&
                response.statusCode < 400 ? (
                  <CheckCircle size={15} />
                ) : (
                  <AlertCircle size={15} />
                )}

                <span className="status-code">
                  {response.statusCode ?? "Response"}
                </span>

                {response.statusText &&
                  !response.statusText.includes(
                    String(response.statusCode)
                  ) && (
                    <span className="status-text">
                      {response.statusText}
                    </span>
                  )}
              </span>

              <span className="response-time">
                <Clock size={15} />
                {response.responseTimeMs ?? "N/A"} ms
              </span>

              {requestTime !== null && (
                <span className="total-time">
                  Total: {requestTime} ms
                </span>
              )}
            </div>
          )}
        </div>

        {responseError && (
          <div className="tester-error">
            <AlertCircle size={17} />
            {responseError}
          </div>
        )}

        {!response && !responseError && !loading && (
          <div className="response-empty">
            <Send size={30} />
            <h3>No response yet</h3>
            <p>Enter a URL and click Send to execute your request.</p>
          </div>
        )}

        {loading && (
          <div className="response-empty">
            <Loader2 size={30} className="tester-spinner" />
            <h3>Sending request...</h3>
            <p>Waiting for API response.</p>
          </div>
        )}

        {comparison && (
          <div
            className={`comparison-card ${
              comparison.passed ? "comparison-pass" : "comparison-fail"
            }`}
          >
            <div className="comparison-heading">
              <div className="comparison-title">
                {comparison.passed ? (
                  <CheckCircle size={22} />
                ) : (
                  <XCircle size={22} />
                )}

                <div>
                  <h3>
                    {comparison.passed ? "TEST PASSED" : "TEST FAILED"}
                  </h3>
                  <p>
                    {comparison.passed
                      ? "Actual response matches all expected values."
                      : "Actual response does not match expected values."}
                  </p>
                </div>
              </div>

              <span className="comparison-count">
                {comparison.checks.filter((item) => item.passed).length}
                {" / "}
                {comparison.checks.length} Passed
              </span>
            </div>

            <div className="comparison-checks">
              {comparison.checks.map((check, index) => (
                <div className="comparison-check" key={index}>
                  {check.passed ? (
                    <CheckCircle size={16} />
                  ) : (
                    <XCircle size={16} />
                  )}

                  <span>{check.name}</span>
                  <strong>{check.passed ? "PASS" : "FAIL"}</strong>
                </div>
              ))}
            </div>

            {comparison.mismatches.length > 0 && (
              <div className="mismatch-section">
                <h4>
                  <AlertCircle size={16} />
                  Mismatch Details
                </h4>

                <div className="mismatch-list">
                  {comparison.mismatches.map((item, index) => (
                    <div className="mismatch-item" key={index}>
                      <strong>{item.path}</strong>

                      <div className="mismatch-values">
                        <div>
                          <span>Expected</span>
                          <code>{formatValue(item.expected)}</code>
                        </div>

                        <div>
                          <span>Actual</span>
                          <code>{formatValue(item.actual)}</code>
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        )}

        {response && (
          <>
            <div className="response-tabs">
              {["Body", "Headers"].map((tab) => (
                <button
                  key={tab}
                  className={responseTab === tab ? "active" : ""}
                  onClick={() => setResponseTab(tab)}
                >
                  {tab}
                </button>
              ))}

              <button
                className={`copy-response-btn ${copied ? "copied" : ""}`}
                onClick={copyResponse}
                title={copied ? "Copied!" : "Copy response"}
              >
                <Copy size={15} />
                {copied ? "Copied" : "Copy"}
              </button>
            </div>

            <div className="response-content">
              {responseTab === "Body" ? (
                <pre>{formatResponseBody()}</pre>
              ) : (
                <pre>
                  {JSON.stringify(response.headers || {}, null, 2)}
                </pre>
              )}
            </div>
          </>
        )}
      </section>

      {/* REQUEST HISTORY */}
      <section className="tester-history-card">
        <div className="tester-history-heading">
          <div>
            <h3>
              <History size={19} />
              Request History
            </h3>
            <p>Previously executed API requests</p>
          </div>

          <div className="history-heading-actions">
            <span className="history-count">
              {requestHistory.length} / 20
            </span>

            <button
              className="clear-history-btn"
              onClick={clearHistory}
              disabled={requestHistory.length === 0}
            >
              <Trash2 size={15} />
              Clear History
            </button>
          </div>
        </div>

        {requestHistory.length === 0 ? (
          <div className="history-empty">
            <History size={30} />
            <h3>No request history</h3>
            <p>Your executed API requests will appear here.</p>
          </div>
        ) : (
          <div className="history-table-wrapper">
            <table className="tester-history-table">
              <thead>
                <tr>
                  <th>Method</th>
                  <th>Request URL</th>
                  <th>Status</th>
                  <th>Test Result</th>
                  <th>Response Time</th>
                  <th>Date & Time</th>
                  <th>Action</th>
                </tr>
              </thead>

              <tbody>
                {requestHistory.map((item) => (
                  <tr key={item.id}>
                    <td>
                      <span
                        className={`history-method method-${item.method.toLowerCase()}`}
                      >
                        {item.method}
                      </span>
                    </td>

                    <td className="history-url" title={item.url}>
                      {item.url}
                    </td>

                    <td>
                      {item.statusCode !== null ? (
                        <span
                          className={`history-status ${
                            item.statusCode >= 200 && item.statusCode < 300
                              ? "success"
                              : item.statusCode >= 300 && item.statusCode < 400
                              ? "redirect"
                              : item.statusCode >= 400 && item.statusCode < 500
                              ? "client-error"
                              : item.statusCode >= 500 && item.statusCode < 600
                              ? "server-error"
                              : "failed"
                          }`}
                        >
                          {item.statusCode}
                        </span>
                      ) : (
                        <span className="history-status failed">
                          <XCircle size={13} />
                          Failed
                        </span>
                      )}
                    </td>

                    <td>
                      {item.comparison ? (
                        <span
                          className={`history-status ${
                            item.comparison.passed ? "success" : "failed"
                          }`}
                        >
                          {item.comparison.passed ? (
                            <CheckCircle size={13} />
                          ) : (
                            <XCircle size={13} />
                          )}

                          {item.comparison.passed ? "PASS" : "FAIL"}
                        </span>
                      ) : (
                        <span className="comparison-not-run">
                          Not tested
                        </span>
                      )}
                    </td>

                    <td>
                      {item.responseTimeMs !== null
                        ? `${item.responseTimeMs} ms`
                        : `${item.totalTime} ms`}
                    </td>

                    <td className="history-date">
                      {formatDate(item.timestamp)}
                    </td>

                    <td>
                      <div className="history-action-buttons">
                        <button
                          className="replay-request-btn"
                          onClick={() => replayRequest(item)}
                          disabled={loading}
                          title="Replay Request"
                        >
                          <RotateCcw size={14} />
                          Replay
                        </button>

                        <button
                          className="delete-history-btn"
                          onClick={() => deleteHistoryItem(item.id)}
                          title="Delete this request"
                        >
                          <Trash2 size={14} />
                          Delete
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}

export default ApiTester;