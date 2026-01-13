# 🚀 QUICK REFERENCE - RUN GUIDE

## ⚡ FASTEST WAY (2 minutes)

### Mac/Linux:
```bash
cd crypto-pipeline
chmod +x quickstart.sh
./quickstart.sh
```

### Windows:
```powershell
cd crypto-pipeline
.\quickstart.bat
```

Done! Application starts at **http://localhost:8080**

---

## 📋 STEP-BY-STEP MANUAL (5 minutes)

### Step 1: Start Kafka (Terminal 1)
```bash
docker run -d -p 9092:9092 \
  -e KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://localhost:9092 \
  -e KAFKA_LISTENER_SECURITY_PROTOCOL_MAP=PLAINTEXT:PLAINTEXT \
  confluentinc/cp-kafka:7.5.0
```

### Step 2: Start MongoDB (Terminal 2)
```bash
docker run -d -p 27017:27017 \
  -e MONGO_INITDB_ROOT_USERNAME=admin \
  -e MONGO_INITDB_ROOT_PASSWORD=admin123 \
  mongo:7.0
```

### Step 3: Set API Key
```bash
export OPENAI_API_KEY="sk-your-key-here"
```

### Step 4: Run Application (Terminal 3)
```bash
cd crypto-pipeline
mvn spring-boot:run
```

**Wait for:** `Anomaly detection streaming job started successfully`

---

## ✅ TEST IMMEDIATELY

```bash
# Check status
curl http://localhost:8080/api/anomaly-detection/status

# Get statistics
curl http://localhost:8080/api/market-alerts/stats | jq

# Get anomalies (wait 30 seconds first)
curl http://localhost:8080/api/market-alerts/anomalies | jq

# Get price history
curl http://localhost:8080/api/sentiment/price-history/BTC/USD | jq
```

---

## 🛑 STOP APPLICATION

```bash
Ctrl+C   # In the terminal running the app
```

---

## 📚 FULL DOCUMENTATION

See these files:
- **README.md** - Overview and quick start
- **SETUP_AND_RUN.md** - Detailed step-by-step guide
- **quickstart.sh** - Automated setup (Linux/Mac)
- **quickstart.bat** - Automated setup (Windows)

---

## 🔧 COMMON ISSUES

| Issue | Solution |
|-------|----------|
| Port 8080 in use | `lsof -i :8080` then `kill -9 <PID>` |
| Kafka not running | Run: `docker run -d -p 9092:9092 ...` |
| MongoDB not running | Run: `docker run -d -p 27017:27017 ...` |
| No API key | Set: `export OPENAI_API_KEY="sk-..."` |
| Build fails | Run: `mvn clean install -U -DskipTests` |

---

## 📡 API QUICK REFERENCE

| Endpoint | Method | Purpose |
|----------|--------|---------|
| /api/anomaly-detection/start | POST | Start streaming |
| /api/anomaly-detection/stop | POST | Stop streaming |
| /api/anomaly-detection/status | GET | Check status |
| /api/market-alerts/anomalies | GET | Get anomalies |
| /api/market-alerts/stats | GET | Get statistics |
| /api/sentiment/analyze | POST | Generate sentiment |
| /api/sentiment/price-history/{symbol} | GET | Price history |

---

## 💾 DATA LOCATIONS

**MongoDB collections:**
- `market_alerts` - Processed data with LLM sentiment
- `price_history` - Historical prices (last 24 hours)

**Query example:**
```bash
mongosh --username admin --password admin123

use crypto-pipeline
db.market_alerts.find({isAnomaly: true}).pretty()
```

---

## 🎯 EXPECTED FLOW

1. Producer sends crypto prices → Kafka
2. Spark processes in real-time
3. Anomalies detected (>5% drop)
4. Data saved to MongoDB
5. LLM analyzes anomalies (GPT-4)
6. Sentiment stored with alerts
7. Query via REST APIs

---

**Questions? Check SETUP_AND_RUN.md for detailed guide!**
