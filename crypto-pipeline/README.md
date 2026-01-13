# Crypto-Pipeline: Real-Time Market Data Pipeline with AI

Complete real-time cryptocurrency price monitoring system with anomaly detection and LLM-powered market sentiment analysis.

## 🚀 Quick Start (Easiest Way)

### Option 1: Using Quick Start Script (Recommended)

**On Linux/macOS:**
```bash
cd crypto-pipeline
chmod +x quickstart.sh
./quickstart.sh
```

**On Windows (PowerShell):**
```powershell
cd crypto-pipeline
.\quickstart.bat
```

The script will:
1. ✅ Check Java & Maven
2. ✅ Start Docker services (Kafka + MongoDB)
3. ✅ Ask for OpenAI API Key
4. ✅ Build the project
5. ✅ Start the application

---

## 🏃 Manual Quick Start (5 minutes)

### 1. Start Services with Docker

```bash
# Start Kafka and MongoDB
docker run -d -p 9092:9092 \
  -e KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://localhost:9092 \
  -e KAFKA_LISTENER_SECURITY_PROTOCOL_MAP=PLAINTEXT:PLAINTEXT \
  confluentinc/cp-kafka:7.5.0

docker run -d -p 27017:27017 \
  -e MONGO_INITDB_ROOT_USERNAME=admin \
  -e MONGO_INITDB_ROOT_PASSWORD=admin123 \
  mongo:7.0
```

### 2. Set OpenAI API Key

```bash
export OPENAI_API_KEY="sk-your-key-here"
```

### 3. Build & Run

```bash
cd crypto-pipeline
mvn clean package -DskipTests
java -jar target/crypto-pipeline-1.0.0.jar
```

**Or use Maven directly:**
```bash
mvn spring-boot:run
```

### 4. Wait for Startup

Application ready when you see:
```
Anomaly detection streaming job started successfully
Tomcat started on port(s): 8080
```

---

## 📊 Testing the Application

### Check Status
```bash
curl http://localhost:8080/api/anomaly-detection/status
```

### Start Anomaly Detection
```bash
curl -X POST http://localhost:8080/api/anomaly-detection/start
```

### Get Anomalies (wait 30+ seconds)
```bash
curl http://localhost:8080/api/market-alerts/anomalies | jq
```

### Get Statistics
```bash
curl http://localhost:8080/api/market-alerts/stats | jq
```

### Get Market Sentiment
```bash
curl http://localhost:8080/api/sentiment/price-history/BTC/USD | jq
```

### Manual Sentiment Analysis
```bash
curl -X POST "http://localhost:8080/api/sentiment/analyze?symbol=BTC/USD&currentPrice=42750&movingAverage=45000&percentageChange=-0.05" | jq
```

---

## 🏗️ Project Structure

```
crypto-pipeline/
├── pom.xml                          # Maven dependencies
├── SETUP_AND_RUN.md                 # Detailed setup guide
├── quickstart.sh                    # Linux/macOS startup script
├── quickstart.bat                   # Windows startup script
└── src/main/java/com/example/cryptopipeline/
    ├── config/                      # Kafka, MongoDB, Spark, OpenAI configs
    ├── controller/                  # REST API endpoints
    ├── document/                    # MongoDB models (MarketAlert, PriceHistory)
    ├── model/                       # Data models (CryptoPrice)
    ├── producer/                    # Kafka price producer
    ├── repository/                  # MongoDB repositories
    └── service/                     # Business logic (Anomaly detection, LLM, etc.)
```

---

## 📡 API Endpoints

### Anomaly Detection Control
- `POST /api/anomaly-detection/start` - Start streaming
- `POST /api/anomaly-detection/stop` - Stop streaming
- `GET /api/anomaly-detection/status` - Check status

### Market Alerts (Query Results)
- `GET /api/market-alerts/anomalies` - Get anomalies
- `GET /api/market-alerts/critical` - Get critical alerts
- `GET /api/market-alerts/symbol/{symbol}` - Filter by symbol
- `GET /api/market-alerts/time-range?startTime=X&endTime=Y` - Time range query
- `GET /api/market-alerts/stats` - Get statistics

### Market Sentiment (LLM Analysis)
- `POST /api/sentiment/analyze` - Generate sentiment
- `POST /api/sentiment/analyze/context` - Advanced analysis
- `GET /api/sentiment/price-history/{symbol}` - Price history
- `GET /api/sentiment/statistics/{symbol}` - Price statistics

---

## ⚙️ Configuration

Edit `src/main/resources/application.properties`:

```properties
# Kafka
spring.kafka.bootstrap-servers=localhost:9092

# MongoDB
spring.data.mongodb.uri=mongodb://admin:admin123@localhost:27017/crypto-pipeline

# OpenAI
spring.ai.openai.api-key=sk-your-key-here
spring.ai.openai.chat.options.model=gpt-4-turbo
spring.ai.openai.chat.options.temperature=0.7

# LLM Control
app.llm.enabled=true
```

---

## 🔍 Monitoring

### View Logs
```bash
# In the running application terminal
# You'll see:
# - Price publications (every 2 sec)
# - Spark processing
# - LLM API calls
# - MongoDB writes
```

### Query MongoDB
```bash
mongosh --username admin --password admin123

use crypto-pipeline
db.market_alerts.find({isAnomaly: true}).pretty()
db.price_history.find().limit(5).pretty()
```

### Check Kafka Topics
```bash
kafka-topics --list --bootstrap-server localhost:9092
kafka-console-consumer --bootstrap-server localhost:9092 --topic market-data --from-beginning
```

---

## 🐛 Troubleshooting

### Port Already in Use
```bash
# Find and kill process on port 8080
lsof -i :8080
kill -9 <PID>
```

### Kafka/MongoDB Not Running
```bash
# Verify connections
nc -z localhost 9092  # Kafka
nc -z localhost 27017 # MongoDB

# Or use Docker
docker ps  # See running containers
```

### LLM Not Working
- Check OpenAI API key is valid
- Check account has credits
- Disable LLM: set `app.llm.enabled=false`

### Build Failures
```bash
# Clear Maven cache and rebuild
mvn clean install -U -DskipTests
```

---

## 📋 Features

✅ **Real-Time Price Stream** - 2-second intervals via Kafka  
✅ **Anomaly Detection** - 30-second moving average, 5% threshold  
✅ **MongoDB Storage** - Persist alerts and history  
✅ **AI-Powered Analysis** - GPT-4 market sentiment per anomaly  
✅ **REST APIs** - Full control and query interface  
✅ **Price Statistics** - Volatility, min/max calculations  
✅ **Batch Processing** - Reliable Spark foreachBatch writes  
✅ **Error Handling** - Graceful failures and fallbacks  

---

## 📚 Full Documentation

See `SETUP_AND_RUN.md` for:
- Detailed prerequisites
- Step-by-step installation
- Docker Compose setup
- Local installation guide
- Complete API reference
- Troubleshooting guide

---

## 🎯 How It Works

```
┌─────────────────────────────────────────────────────────────┐
│  Kafka Producer (every 2 seconds)                           │
│  Publishes: {"symbol": "BTC/USD", "price": 45000, ...}     │
└──────────────────────┬──────────────────────────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────────────────────────┐
│  Spark Streaming (Real-time processing)                     │
│  - Parse JSON from Kafka                                    │
│  - Calculate 30-sec moving average                          │
│  - Detect anomalies (5% drop)                               │
└──────────────────────┬──────────────────────────────────────┘
                       │
                ┌──────┴──────┐
                │             │
                ▼             ▼
         ┌──────────┐   ┌──────────┐
         │ Normal   │   │ Anomaly  │
         │ Records  │   │ Records  │
         └────┬─────┘   └────┬─────┘
              │               │
              │          ┌────▼─────────────┐
              │          │  Retrieve Last   │
              │          │  10 Prices       │
              │          │  From History    │
              │          └────┬─────────────┘
              │               │
              │          ┌────▼─────────────┐
              │          │  Call GPT-4 LLM  │
              │          │  For Sentiment   │
              │          └────┬─────────────┘
              │               │
              └───────┬───────┘
                      │
                      ▼
         ┌─────────────────────────┐
         │  Save to MongoDB        │
         │  market_alerts          │
         │  (with sentiment)       │
         └─────────────────────────┘
                      │
                      ▼
         ┌─────────────────────────┐
         │  Query via REST APIs    │
         │  - Stats                │
         │  - Anomalies            │
         │  - Sentiment            │
         └─────────────────────────┘
```

---

## 💡 Next Steps

1. **Run the application** using quickstart script
2. **Monitor logs** as prices stream in
3. **Query APIs** to see results
4. **Check MongoDB** for persisted data
5. **Customize** thresholds and settings

---

## ❓ Questions?

Check `SETUP_AND_RUN.md` for detailed documentation of every aspect!

---

**Happy streaming! 🚀**
