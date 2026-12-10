import React, { useEffect, useState } from "react";
import App from "../App";
import Auth from "./Auth";

function AuthWrapper() {
    const getSavedUser = () => {
        try {
            return JSON.parse(localStorage.getItem("monitorx_user")) || null;
        } catch {
            return null;
        }
    };

    const [isAuthenticated, setIsAuthenticated] = useState(
        Boolean(localStorage.getItem("monitorx_token"))
    );

    const [user, setUser] = useState(getSavedUser);

    useEffect(() => {
        const handleUnauthorized = () => {
            localStorage.removeItem("monitorx_token");
            localStorage.removeItem("monitorx_user");

            setUser(null);
            setIsAuthenticated(false);
        };

        window.addEventListener(
            "monitorx:unauthorized",
            handleUnauthorized
        );

        return () => {
            window.removeEventListener(
                "monitorx:unauthorized",
                handleUnauthorized
            );
        };
    }, []);

    const handleAuthSuccess = (data) => {
        setUser({
            userId: data.userId,
            fullName: data.fullName,
            email: data.email,
            role: data.role
        });

        setIsAuthenticated(true);
    };

    const handleLogout = () => {
        localStorage.removeItem("monitorx_token");
        localStorage.removeItem("monitorx_user");

        setUser(null);
        setIsAuthenticated(false);
    };

    if (!isAuthenticated) {
        return <Auth onAuthSuccess={handleAuthSuccess} />;
    }

    return (
        <>
            <div style={{
                position: "absolute",
                top: "12px",
                left: "50%",
                right: "auto",
                transform: "translateX(-50%)",
                zIndex: 9999,
                display: "flex",
                alignItems: "center",
                gap: "12px",
                background: "#151f32",
                border: "1px solid #334155",
                padding: "9px 14px",
                borderRadius: "10px",
                color: "#ffffff",
                boxShadow: "0 4px 15px rgba(0,0,0,0.3)"
            }}>
                <div style={{
                    width: "34px",
                    height: "34px",
                    borderRadius: "50%",
                    background: "#2563eb",
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    fontWeight: "bold"
                }}>
                    {user?.fullName?.charAt(0)?.toUpperCase() || "U"}
                </div>

                <div>
                    <div style={{
                        fontSize: "13px",
                        fontWeight: "bold"
                    }}>
                        {user?.fullName || "MonitorX User"}
                    </div>

                    <div style={{
                        fontSize: "11px",
                        color: "#94a3b8"
                    }}>
                        {user?.email || ""}
                    </div>
                </div>

                <button
                    onClick={handleLogout}
                    style={{
                        background: "#dc2626",
                        color: "#ffffff",
                        border: "none",
                        padding: "8px 12px",
                        borderRadius: "6px",
                        cursor: "pointer",
                        fontWeight: "bold"
                    }}
                >
                    Logout
                </button>
            </div>

            <App />
        </>
    );
}

export default AuthWrapper;