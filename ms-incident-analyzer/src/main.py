"""
Incident Analyzer Worker - Python Microservice.

Subscribes to Zeebe job type 'analyze-incident-severity', evaluates system metrics
(CPU usage and response time), and determines incident severity along with recommended remediation actions.
"""

import asyncio
import os
from typing import Any, Dict
from pyzeebe import ZeebeWorker, create_insecure_channel


async def analyze_severity(cpu_usage: float, response_time: int) -> Dict[str, Any]:
    """
    Analyzes incident metrics to classify incident severity and select remediation strategy.

    Args:
        cpu_usage (float): CPU utilization percentage (e.g. 92.5).
        response_time (int): Service response latency in milliseconds (e.g. 3500).

    Returns:
        Dict[str, Any]: Evaluated severity ('HIGH' | 'LOW') and recommended remediation action.
    """
    print(f"[Python Worker] Analyzing incident metrics: CPU Usage = {cpu_usage}%, Response Time = {response_time}ms")

    if cpu_usage > 85 or response_time > 3000:
        severity = "HIGH"
        action = "PAGER_DUTY_ALERT"
    else:
        severity = "LOW"
        action = "AUTO_RESTART_ATTEMPT"

    return {
        "severity": severity,
        "recommended_action": action
    }


async def main() -> None:
    """
    Initializes gRPC communication channel with Zeebe broker, registers job handlers,
    and starts asynchronous task polling loop.
    """
    hostname = os.getenv("ZEEBE_HOSTNAME", "localhost")
    port = int(os.getenv("ZEEBE_PORT", 26500))

    channel = create_insecure_channel(grpc_address=f"{hostname}:{port}")
    worker = ZeebeWorker(channel)

    worker.task(task_type="analyze-incident-severity")(analyze_severity)

    print(f"[Python Worker] Connecting to Zeebe at {hostname}:{port}...")
    print("[Python Worker] Listening to tasks of type 'analyze-incident-severity'...")

    await worker.work()


if __name__ == "__main__":
    asyncio.run(main())