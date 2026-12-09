import "./SchemaImpact.css";
import { useEffect, useState, useRef } from "react";
import axios from "axios";
import { API_BASE_URL } from "../axiosConfig";
import html2canvas from "html2canvas";
import { jsPDF } from "jspdf";

import {
  BrainCircuit,
  AlertTriangle,
  ShieldCheck,
  RefreshCw,
  Sparkles,
  Activity,
  FileWarning,
  CheckCircle,
  ShieldAlert,
  Lightbulb,
  Target,
  FileText,
  Download,
} from "lucide-react";

const API_BASE = API_BASE_URL;

function SchemaImpact() {
  const [apis, setApis] = useState([]);
  const [selectedApi, setSelectedApi] = useState("");
  const [changes, setChanges] = useState([]);
  const [impacts, setImpacts] = useState([]);
  const [aiExplanation, setAiExplanation] = useState("");

  const [loading, setLoading] = useState(false);
  const [analysisRunning, setAnalysisRunning] = useState(false);
  const [refreshing, setRefreshing] = useState(false);
  const [downloadingPDF, setDownloadingPDF] = useState(false);

  const [error, setError] = useState("");
  const [successMessage, setSuccessMessage] = useState("");

  const reportRef = useRef(null);

  // Load monitored APIs
  useEffect(() => {
    fetchApis();
  }, []);

  // Automatically dismiss success and error messages after 2 seconds
  useEffect(() => {
    if (successMessage || error) {
      const timer = setTimeout(() => {
        setSuccessMessage("");
        setError("");
      }, 2000);

      return () => clearTimeout(timer);
    }
  }, [successMessage, error]);

  const fetchApis = async () => {
    try {
      const response = await axios.get(`${API_BASE}/monitored`);

      setApis(response.data);

      if (response.data.length > 0) {
        setSelectedApi(String(response.data[0].id));
      }
    } catch (err) {
      setError("Unable to load monitored APIs.");
    }
  };

  // Get only the latest schema comparison records
  const getLatestComparisonChanges = (allChanges) => {
    if (!Array.isArray(allChanges) || allChanges.length === 0) {
      return [];
    }

    const validChanges = allChanges.filter(
      (change) =>
        change.comparisonId &&
        String(change.comparisonId).trim() !== ""
    );

    if (validChanges.length === 0) {
      return [];
    }

    const sortedChanges = [...validChanges].sort((a, b) => {
      const dateA = new Date(a.detectedAt || 0).getTime();
      const dateB = new Date(b.detectedAt || 0).getTime();

      if (dateB !== dateA) {
        return dateB - dateA;
      }

      return Number(b.id) - Number(a.id);
    });

    const latestComparisonId = sortedChanges[0].comparisonId;

    return sortedChanges.filter(
      (change) => change.comparisonId === latestComparisonId
    );
  };

  // Fetch schema and impact data whenever API selection changes
  useEffect(() => {
    if (selectedApi) {
      fetchAnalysisData();
    }
  }, [selectedApi]);

  // Fetch schema changes and consumer impact records
  const fetchAnalysisData = async () => {
    if (!selectedApi) return false;

    try {
      setError("");
      setAiExplanation("");

      const [changesResponse, impactsResponse] = await Promise.all([
        axios.get(`${API_BASE}/schema/changes/${selectedApi}`),
        axios.get(`${API_BASE}/impact/api/${selectedApi}`),
      ]);

      const latestChanges = getLatestComparisonChanges(
        changesResponse.data
      );

      setChanges(latestChanges);

      setImpacts(
        Array.isArray(impactsResponse.data)
          ? impactsResponse.data
          : []
      );

      return true;
    } catch (err) {
      console.error("Schema analysis data loading failed:", err);

      setError(
        err.response?.data?.message ||
          "Unable to load schema and impact analysis data."
      );

      return false;
    }
  };

  // Refresh button handler
  const handleRefresh = async () => {
    if (!selectedApi || refreshing || analysisRunning) return;

    try {
      setRefreshing(true);
      setError("");
      setSuccessMessage("");

      const success = await fetchAnalysisData();

      if (success) {
        setSuccessMessage(
          "AI Impact Analysis data refreshed successfully."
        );
      }
    } finally {
      setRefreshing(false);
    }
  };

  // One-click schema capture and consumer impact analysis
  const runFullAnalysis = async () => {
    if (!selectedApi || analysisRunning || refreshing) return;

    try {
      setAnalysisRunning(true);
      setError("");
      setSuccessMessage("");
      setAiExplanation("");

      await axios.post(
        `${API_BASE}/analysis/run/${selectedApi}`
      );

      const [changesResponse, impactsResponse] = await Promise.all([
        axios.get(`${API_BASE}/schema/changes/${selectedApi}`),
        axios.get(`${API_BASE}/impact/api/${selectedApi}`),
      ]);

      const latestChanges = getLatestComparisonChanges(
        changesResponse.data
      );

      setChanges(latestChanges);

      setImpacts(
        Array.isArray(impactsResponse.data)
          ? impactsResponse.data
          : []
      );

      setSuccessMessage(
        "API schema captured and consumer impact analysis completed successfully."
      );
    } catch (err) {
      console.error("Full analysis failed:", err);

      setError(
        err.response?.data?.message ||
          "Full analysis failed. Please check the backend."
      );
    } finally {
      setAnalysisRunning(false);
    }
  };

  // Generate Gemini AI analysis
  const generateAIAnalysis = async () => {
    if (!selectedApi || loading || analysisRunning) return;

    try {
      setLoading(true);
      setError("");
      setSuccessMessage("");
      setAiExplanation("");

      const response = await axios.post(
        `${API_BASE}/ai/explain/${selectedApi}`
      );

      setAiExplanation(response.data.aiExplanation);

      setSuccessMessage("Gemini AI analysis generated successfully.");
    } catch (err) {
      console.error("AI analysis failed:", err);

      setError(
        err.response?.data?.message ||
          "AI analysis failed. Please check the backend."
      );
    } finally {
      setLoading(false);
    }
  };

  // Download AI Report as PDF with section-wise pagination
  const downloadPDF = async () => {
    if (!reportRef.current || downloadingPDF) return;

    try {
      setDownloadingPDF(true);
      setError("");

      const report = reportRef.current;

      const pdf = new jsPDF("p", "mm", "a4");

      const pdfWidth = pdf.internal.pageSize.getWidth();
      const pdfHeight = pdf.internal.pageSize.getHeight();

      const margin = 10;
      const contentWidth = pdfWidth - margin * 2;
      const bottomLimit = pdfHeight - margin;
      const pageContentHeight = pdfHeight - margin * 2;

      const sections = Array.from(
        report.querySelectorAll(
          ".ai-report-header, .ai-report-overview, .ai-report-section, .ai-report-footer"
        )
      );

      let currentY = margin;

      for (const section of sections) {
        const canvas = await html2canvas(section, {
          scale: 2,
          useCORS: true,
          backgroundColor: "#0b1425",
          logging: false,
          onclone: (clonedDocument) => {
            const downloadButton = clonedDocument.querySelector(
              ".ai-download-btn"
            );

            if (downloadButton) {
              downloadButton.style.display = "none";
            }
          },
        });

        const imageData = canvas.toDataURL("image/png");

        const imageHeight =
          (canvas.height * contentWidth) / canvas.width;

        if (
          currentY > margin &&
          currentY + imageHeight > bottomLimit
        ) {
          pdf.addPage();
          currentY = margin;
        }

        if (imageHeight > pageContentHeight) {
          let remainingHeight = imageHeight;
          let sourceY = 0;

          while (remainingHeight > 0) {
            const availableHeight = bottomLimit - currentY;

            if (availableHeight <= 0) {
              pdf.addPage();
              currentY = margin;
              continue;
            }

            const sliceHeight = Math.min(
              availableHeight,
              remainingHeight
            );

            const sourceHeight =
              (sliceHeight / imageHeight) * canvas.height;

            const sliceCanvas = document.createElement("canvas");

            sliceCanvas.width = canvas.width;
            sliceCanvas.height = Math.ceil(sourceHeight);

            const context = sliceCanvas.getContext("2d");

            context.drawImage(
              canvas,
              0,
              sourceY,
              canvas.width,
              sourceHeight,
              0,
              0,
              canvas.width,
              sourceHeight
            );

            pdf.addImage(
              sliceCanvas.toDataURL("image/png"),
              "PNG",
              margin,
              currentY,
              contentWidth,
              sliceHeight
            );

            sourceY += sourceHeight;
            remainingHeight -= sliceHeight;
            currentY += sliceHeight;

            if (remainingHeight > 0) {
              pdf.addPage();
              currentY = margin;
            }
          }
        } else {
          pdf.addImage(
            imageData,
            "PNG",
            margin,
            currentY,
            contentWidth,
            imageHeight
          );

          currentY += imageHeight + 5;
        }

        if (currentY >= bottomLimit) {
          pdf.addPage();
          currentY = margin;
        }
      }

      const date = new Date().toISOString().slice(0, 10);

      pdf.save(
        `MonitorX_AI_Report_API-${selectedApi}_${date}.pdf`
      );

      setSuccessMessage("AI report PDF downloaded successfully.");
    } catch (err) {
      console.error("PDF generation failed:", err);
      setError("Unable to generate PDF. Please try again.");
    } finally {
      setDownloadingPDF(false);
    }
  };

  const breakingChanges = changes.filter(
    (change) => change.breakingChange
  );

  const impactedRecords = impacts.filter(
    (impact) => impact.impactStatus === "IMPACTED"
  );

  const safeRecords = impacts.filter(
    (impact) => impact.impactStatus === "NOT_IMPACTED"
  );

  const getChangeClass = (type) => {
    return type?.toLowerCase() || "unknown";
  };

  // Convert Gemini Markdown response into individual sections
  const parseAIReport = (report) => {
    if (!report) return [];

    const normalizedReport = report.replace(/\r\n/g, "\n");

    const sections = normalizedReport.split(
      /(?=^#{1,4}\s*(?:SECTION\s*)?\d+\.?\s*|^#{1,4}\s+)/im
    );

    return sections
      .map((section) => {
        const lines = section.trim().split("\n");

        const headingLine = lines.shift() || "";

        const title = headingLine
          .replace(/^#{1,4}\s*/, "")
          .replace(/^SECTION\s*\d+\s*/i, "")
          .replace(/^\d+\.\s*/, "")
          .replace(/\*\*/g, "")
          .trim();

        const content = lines
          .filter((line) => !/^---+$/.test(line.trim()))
          .join("\n")
          .trim();

        return {
          title,
          content,
        };
      })
      .filter((section) => {
        return (
          section.title &&
          !/^here is the api change impact analysis/i.test(section.title)
        );
      });
  };

  // Render bold text and inline code safely
  const renderInlineText = (text) => {
    return text.split(/(\*\*.*?\*\*|`.*?`)/g).map((part, index) => {
      if (part.startsWith("**") && part.endsWith("**")) {
        return (
          <strong key={index}>
            {part.slice(2, -2)}
          </strong>
        );
      }

      if (part.startsWith("`") && part.endsWith("`")) {
        return (
          <code key={index}>
            {part.slice(1, -1)}
          </code>
        );
      }

      return part;
    });
  };

  // Render report paragraphs, bullets and numbered recommendations
  const renderSectionContent = (content) => {
    const lines = content.split("\n").filter(
      (line) => line.trim() && !/^---+$/.test(line.trim())
    );

    return lines.map((line, index) => {
      const trimmed = line.trim();

      if (/^[-*]\s+/.test(trimmed)) {
        return (
          <div className="ai-report-bullet" key={index}>
            <span className="ai-bullet-dot"></span>
            <p>
              {renderInlineText(trimmed.replace(/^[-*]\s+/, ""))}
            </p>
          </div>
        );
      }

      if (/^\d+\.\s+/.test(trimmed)) {
        return (
          <div className="ai-report-action" key={index}>
            <span className="ai-action-number">
              {trimmed.match(/^\d+/)[0]}
            </span>

            <p>
              {renderInlineText(trimmed.replace(/^\d+\.\s+/, ""))}
            </p>
          </div>
        );
      }

      if (trimmed.startsWith(">")) {
        return (
          <p className="ai-report-note" key={index}>
            {renderInlineText(trimmed.replace(/^>\s*/, ""))}
          </p>
        );
      }

      return (
        <p className="ai-report-paragraph" key={index}>
          {renderInlineText(trimmed)}
        </p>
      );
    });
  };

  const getSectionIcon = (title) => {
    const lower = title.toLowerCase();

    if (lower.includes("summary")) return FileText;
    if (lower.includes("breaking")) return AlertTriangle;
    if (lower.includes("impacted")) return Target;
    if (lower.includes("risk")) return ShieldAlert;
    if (lower.includes("recommended")) return Lightbulb;

    return BrainCircuit;
  };

  const getSectionClass = (title) => {
    const lower = title.toLowerCase();

    if (lower.includes("breaking")) return "breaking-section";
    if (lower.includes("risk")) return "risk-section";
    if (lower.includes("impacted")) return "impact-section";
    if (lower.includes("recommended")) return "recommendation-section";

    return "summary-section";
  };

  const aiSections = parseAIReport(aiExplanation);

  return (
    <div className="schema-impact-page">

      {/* Header */}
      <div className="schema-impact-header">
        <div>
          <h1>AI Impact Analysis</h1>
          <p>
            Detect API changes, identify affected applications and
            generate AI-powered recommendations.
          </p>
        </div>

        <div style={{ display: "flex", gap: "10px", flexWrap: "wrap" }}>

          <button
            className="schema-refresh-btn"
            onClick={runFullAnalysis}
            disabled={!selectedApi || analysisRunning || refreshing}
          >
            {analysisRunning ? (
              <>
                <RefreshCw size={16} className="schema-spin" />
                Running Analysis...
              </>
            ) : (
              <>
                <BrainCircuit size={16} />
                Run Full Analysis
              </>
            )}
          </button>

          <button
            className="schema-refresh-btn"
            onClick={handleRefresh}
            disabled={!selectedApi || refreshing || analysisRunning}
          >
            {refreshing ? (
              <>
                <RefreshCw size={16} className="schema-spin" />
                Refreshing...
              </>
            ) : (
              <>
                <RefreshCw size={16} />
                Refresh
              </>
            )}
          </button>

        </div>
      </div>

      {/* API Selector */}
      <div className="schema-api-selector">
        <label>Select Monitored API</label>

        <select
          value={selectedApi}
          onChange={(e) => setSelectedApi(e.target.value)}
          disabled={analysisRunning || refreshing}
        >
          {apis.map((api) => (
            <option key={api.id} value={api.id}>
              {api.name} (API-{api.id})
            </option>
          ))}
        </select>
      </div>

      {/* Error Message */}
      {error && (
        <div className="schema-error">
          <AlertTriangle size={18} />
          {error}
        </div>
      )}

      {/* Success Message */}
      {successMessage && (
        <div
          style={{
            display: "flex",
            alignItems: "center",
            gap: "10px",
            padding: "14px 18px",
            marginBottom: "18px",
            borderRadius: "10px",
            background: "rgba(34, 197, 94, 0.10)",
            border: "1px solid rgba(34, 197, 94, 0.35)",
            color: "#4ade80",
            fontSize: "14px",
          }}
        >
          <CheckCircle size={18} />
          {successMessage}
        </div>
      )}

      {/* Statistics */}
      <div className="schema-stats-grid">

        <div className="schema-stat-card">
          <div className="schema-stat-icon">
            <Activity size={22} />
          </div>

          <div>
            <p>Total Schema Changes</p>
            <h2>{changes.length}</h2>
          </div>
        </div>

        <div className="schema-stat-card">
          <div className="schema-stat-icon breaking">
            <AlertTriangle size={22} />
          </div>

          <div>
            <p>Breaking Changes</p>
            <h2>{breakingChanges.length}</h2>
          </div>
        </div>

        <div className="schema-stat-card">
          <div className="schema-stat-icon impacted">
            <FileWarning size={22} />
          </div>

          <div>
            <p>Impacted Records</p>
            <h2>{impactedRecords.length}</h2>
          </div>
        </div>

        <div className="schema-stat-card">
          <div className="schema-stat-icon safe">
            <ShieldCheck size={22} />
          </div>

          <div>
            <p>Safe Records</p>
            <h2>{safeRecords.length}</h2>
          </div>
        </div>

      </div>

      {/* Schema Changes */}
      <div className="schema-section">

        <div className="schema-section-heading">
          <div>
            <h2>Detected Schema Changes</h2>
            <p>Changes detected between API response versions.</p>
          </div>
        </div>

        <div className="schema-table-container">
          <table className="schema-table">

            <thead>
              <tr>
                <th>Field Path</th>
                <th>Change Type</th>
                <th>Old Type</th>
                <th>New Type</th>
                <th>Breaking Change</th>
              </tr>
            </thead>

            <tbody>
              {changes.length > 0 ? (
                changes.map((change) => (
                  <tr key={change.id}>
                    <td>{change.fieldPath}</td>

                    <td>
                      <span className={`schema-badge ${getChangeClass(change.changeType)}`}>
                        {change.changeType}
                      </span>
                    </td>

                    <td>{change.oldType || "-"}</td>
                    <td>{change.newType || "-"}</td>

                    <td>
                      <span
                        className={`schema-badge ${
                          change.breakingChange ? "danger" : "safe"
                        }`}
                      >
                        {change.breakingChange
                          ? "BREAKING"
                          : "NON-BREAKING"}
                      </span>
                    </td>
                  </tr>
                ))
              ) : (
                <tr>
                  <td colSpan="5" className="schema-empty">
                    No schema changes detected for this API.
                  </td>
                </tr>
              )}
            </tbody>

          </table>
        </div>

      </div>

      {/* Consumer Impact */}
      <div className="schema-section">

        <div className="schema-section-heading">
          <div>
            <h2>Consumer Impact Analysis</h2>
            <p>Registered application dependency analysis.</p>
          </div>
        </div>

        <div className="schema-table-container">
          <table className="schema-table">

            <thead>
              <tr>
                <th>Consumer ID</th>
                <th>Field Path</th>
                <th>Change Type</th>
                <th>Criticality</th>
                <th>Impact Status</th>
              </tr>
            </thead>

            <tbody>
              {impacts.length > 0 ? (
                impacts.map((impact) => (
                  <tr key={impact.id}>
                    <td>APP-{impact.consumerApplicationId}</td>
                    <td>{impact.fieldPath}</td>
                    <td>{impact.changeType}</td>
                    <td>{impact.criticality}</td>

                    <td>
                      <span
                        className={`schema-badge ${
                          impact.impactStatus === "IMPACTED"
                            ? "danger"
                            : "safe"
                        }`}
                      >
                        {impact.impactStatus}
                      </span>
                    </td>
                  </tr>
                ))
              ) : (
                <tr>
                  <td colSpan="5" className="schema-empty">
                    No impact records available.
                  </td>
                </tr>
              )}
            </tbody>

          </table>
        </div>

      </div>

      {/* Gemini AI Intelligence */}
      <div className="ai-analysis-section">

        <div className="ai-analysis-heading">
          <div className="ai-heading-icon">
            <BrainCircuit size={25} />
          </div>

          <div>
            <h2>Gemini AI Intelligence</h2>
            <p>
              AI-powered change explanation, risk assessment and
              recommended solutions.
            </p>
          </div>
        </div>

        <button
          className="ai-generate-btn"
          onClick={generateAIAnalysis}
          disabled={
            loading ||
            analysisRunning ||
            refreshing ||
            !selectedApi
          }
        >
          {loading ? (
            <>
              <RefreshCw size={18} className="schema-spin" />
              Generating Analysis...
            </>
          ) : (
            <>
              <Sparkles size={18} />
              Generate AI Analysis
            </>
          )}
        </button>

        {/* Professional AI Report */}
        {aiExplanation && (

          <div className="ai-professional-report" ref={reportRef}>

            <div className="ai-report-header">

              <div className="ai-report-title">
                <div className="ai-report-icon">
                  <BrainCircuit size={23} />
                </div>

                <div>
                  <h2>AI Intelligence Report</h2>
                  <p>Generated by Gemini AI | MonitorX</p>
                </div>
              </div>

              <div className="ai-report-header-actions">

                <div className="ai-report-status">
                  <CheckCircle size={15} />
                  Analysis Complete
                </div>

                <button
                  className="ai-download-btn"
                  onClick={downloadPDF}
                  disabled={downloadingPDF}
                  data-html2canvas-ignore="true"
                >
                  {downloadingPDF ? (
                    <>
                      <RefreshCw size={16} className="schema-spin" />
                      Preparing PDF...
                    </>
                  ) : (
                    <>
                      <Download size={16} />
                      Download PDF
                    </>
                  )}
                </button>

              </div>

            </div>

            {/* Report Overview */}
            <div className="ai-report-overview">

              <div className="ai-overview-card">
                <FileWarning size={21} />
                <span>Schema Changes</span>
                <strong>{changes.length}</strong>
              </div>

              <div className="ai-overview-card">
                <AlertTriangle size={21} />
                <span>Breaking Changes</span>
                <strong>{breakingChanges.length}</strong>
              </div>

              <div className="ai-overview-card">
                <Target size={21} />
                <span>Impacted Records</span>
                <strong>{impactedRecords.length}</strong>
              </div>

              <div className="ai-overview-card">
                <ShieldCheck size={21} />
                <span>Safe Records</span>
                <strong>{safeRecords.length}</strong>
              </div>

            </div>

            {/* AI Report Sections */}
            <div className="ai-report-sections">

              {aiSections.length > 0 ? (

                aiSections.map((section, index) => {

                  const Icon = getSectionIcon(section.title);
                  const sectionClass = getSectionClass(section.title);

                  return (
                    <section
                      className={`ai-report-section ${sectionClass}`}
                      key={index}
                    >

                      <div className="ai-report-section-heading">

                        <div className="ai-section-icon">
                          <Icon size={20} />
                        </div>

                        <div>
                          <span>SECTION {String(index + 1).padStart(2, "0")}</span>
                          <h3>{section.title}</h3>
                        </div>

                      </div>

                      <div className="ai-report-section-content">
                        {renderSectionContent(section.content)}
                      </div>

                    </section>
                  );
                })

              ) : (

                <div className="ai-report-raw">
                  {aiExplanation}
                </div>

              )}

            </div>

            <div className="ai-report-footer">
              <Sparkles size={15} />
              <span>
                Generated using Gemini AI based on available schema
                and consumer impact records.
              </span>
            </div>

          </div>

        )}

      </div>

    </div>
  );
}

export default SchemaImpact;