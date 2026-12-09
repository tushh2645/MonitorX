import React, { useState } from "react";
import axios from "axios";
import { API_BASE_URL } from "../axiosConfig";

const API_URL = `${API_BASE_URL}/auth`;

function Auth({ onAuthSuccess }) {
    const [isLogin, setIsLogin] = useState(true);

    const [formData, setFormData] = useState({
        fullName: "",
        email: "",
        password: ""
    });

    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    const handleChange = (e) => {
        setFormData({
            ...formData,
            [e.target.name]: e.target.value
        });
    };

    const handleSubmit = async (e) => {
        e.preventDefault();

        setError("");

        if (!formData.email || !formData.password) {
            setError("Please fill all required fields.");
            return;
        }

        if (!isLogin && !formData.fullName.trim()) {
            setError("Please enter your full name.");
            return;
        }

        if (formData.password.length < 8) {
            setError("Password must contain at least 8 characters.");
            return;
        }

        try {
            setLoading(true);

            const endpoint = isLogin
                ? `${API_URL}/login`
                : `${API_URL}/register`;

            const payload = isLogin
                ? {
                    email: formData.email,
                    password: formData.password
                }
                : {
                    fullName: formData.fullName,
                    email: formData.email,
                    password: formData.password
                };

            const response = await axios.post(endpoint, payload);

            const data = response.data;

            localStorage.setItem("monitorx_token", data.token);

            localStorage.setItem(
                "monitorx_user",
                JSON.stringify({
                    userId: data.userId,
                    fullName: data.fullName,
                    email: data.email,
                    role: data.role
                })
            );

            onAuthSuccess(data);

        } catch (err) {
            setError(
                err.response?.data?.message ||
                err.response?.data?.error ||
                "Authentication failed. Please check your details."
            );
        } finally {
            setLoading(false);
        }
    };

    const styles = {
        page: {
            minHeight: "100vh",
            display: "flex",
            justifyContent: "center",
            alignItems: "center",
            background: "#0b1120",
            color: "#ffffff",
            fontFamily: "Arial, sans-serif",
            padding: "20px"
        },
        card: {
            width: "100%",
            maxWidth: "420px",
            background: "#151f32",
            padding: "35px",
            borderRadius: "16px",
            border: "1px solid #263449",
            boxShadow: "0 15px 40px rgba(0,0,0,0.3)"
        },
        title: {
            fontSize: "30px",
            fontWeight: "bold",
            textAlign: "center",
            marginBottom: "8px",
            color: "#60a5fa"
        },
        subtitle: {
            textAlign: "center",
            color: "#94a3b8",
            marginBottom: "30px",
            fontSize: "14px"
        },
        label: {
            display: "block",
            marginBottom: "8px",
            fontSize: "14px",
            color: "#cbd5e1"
        },
        input: {
            width: "100%",
            padding: "13px",
            marginBottom: "20px",
            background: "#0f172a",
            border: "1px solid #334155",
            borderRadius: "8px",
            color: "#ffffff",
            fontSize: "14px",
            boxSizing: "border-box",
            outline: "none"
        },
        button: {
            width: "100%",
            padding: "14px",
            background: "#2563eb",
            color: "#ffffff",
            border: "none",
            borderRadius: "8px",
            fontSize: "16px",
            fontWeight: "bold",
            cursor: "pointer",
            marginTop: "5px"
        },
        switchText: {
            textAlign: "center",
            marginTop: "25px",
            color: "#94a3b8",
            fontSize: "14px"
        },
        switchButton: {
            background: "none",
            border: "none",
            color: "#60a5fa",
            cursor: "pointer",
            fontWeight: "bold",
            fontSize: "14px"
        },
        error: {
            background: "#7f1d1d",
            color: "#fecaca",
            padding: "12px",
            borderRadius: "8px",
            marginBottom: "18px",
            fontSize: "13px"
        }
    };

    return (
        <div style={styles.page}>
            <div style={styles.card}>

                <h1 style={styles.title}>MonitorX</h1>

                <p style={styles.subtitle}>
                    Monitor. Detect. Predict. Prevent.
                </p>

                <h2
    style={{
        textAlign: "center",
        marginBottom: "25px",
        color: "#ffffff"
    }}
>
    {isLogin ? "Welcome Back" : "Create Account"}
</h2>

                {error && (
                    <div style={styles.error}>
                        {error}
                    </div>
                )}

                <form onSubmit={handleSubmit}>

                    {!isLogin && (
                        <>
                            <label style={styles.label}>Full Name</label>

                            <input
                                style={styles.input}
                                type="text"
                                name="fullName"
                                placeholder="Enter your full name"
                                value={formData.fullName}
                                onChange={handleChange}
                                required
                            />
                        </>
                    )}

                    <label style={styles.label}>Email Address</label>

                    <input
                        style={styles.input}
                        type="email"
                        name="email"
                        placeholder="Enter your email"
                        value={formData.email}
                        onChange={handleChange}
                        required
                    />

                    <label style={styles.label}>Password</label>

                    <input
                        style={styles.input}
                        type="password"
                        name="password"
                        placeholder="Enter your password"
                        value={formData.password}
                        onChange={handleChange}
                        minLength={8}
                        required
                    />

                    <button
                        type="submit"
                        style={{
                            ...styles.button,
                            opacity: loading ? 0.7 : 1
                        }}
                        disabled={loading}
                    >
                        {loading
                            ? "Please wait..."
                            : isLogin
                                ? "Login"
                                : "Create Account"}
                    </button>

                </form>

                <div style={styles.switchText}>
                    {isLogin
                        ? "Don't have an account?"
                        : "Already have an account?"}

                    <button
                        style={styles.switchButton}
                        onClick={() => {
                            setIsLogin(!isLogin);
                            setError("");
                        }}
                    >
                        {isLogin ? " Register" : " Login"}
                    </button>
                </div>

            </div>
        </div>
    );
}

export default Auth;