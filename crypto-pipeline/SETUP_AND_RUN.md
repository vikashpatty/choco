# Crypto-Pipeline: Setup & Run Guide

## Prerequisites

- **Java**: JDK 17 or higher
- **Maven**: 3.8.1 or higher
- **Kafka**: 3.0+ (for message streaming)
- **MongoDB**: 5.0+ (for data storage)
- **OpenAI API Key**: For LLM sentiment analysis

---

## Option 1: Using Docker (Recommended - Easiest)

### Step 1: Install Docker & Docker Compose
```bash
# Install Docker (if not already installed)
# Visit: https://docs.docker.com/get-docker/
```

### Step 2: Create docker-compose.yml
Create a file in the project root:
```yaml
version: '3.8'

services:
  zookeeper:
    image: confluentinc/cp-zookeeper:7.5.0
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
      ZOOKEEPER_SYNC_LIMIT: 2
      ZOOKEEPER_INIT_LIMIT: 5
    ports:
      - "2181:2181"

  kafka:
    image: confluentinc/cp-kafka:7.5.0
    depends_on:
      - zookeeper
    ports:
      - "9092:9092"
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:29092,PLAINTEXT_HOST://localhost:9092
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: PLAINTEXT:PLAINTEXT,PLAINTEXT_HOST:PLAINTEXT
      KAFKA_INTER_BROKER_LISTENER_NAME: PLAINTEXT
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1

  mongodb:
    image: mongo:7.0
    ports:
      - "27017:27017"
    environment:
      MONGO_INITDB_ROOT_USERNAME: admin
      MONGO_INITDB_ROOT_PASSWORD: admin123
    volumes:
      - mongo_data:/data/db

volumes:
  mongo_data:
```

### Step 3: Start Services with Docker Compose
```bash
cd /workspaces/choco/crypto-pipeline
docker-compose up -d
```

Wait 30 seconds for services to start, then proceed to Step 5.

---

## Option 2: Local Installation (Manual Setup)

### Step 1: Install & Start Kafka Locally

**On macOS with Homebrew:**
```bash
brew install kafka

# Start Zookeeper
zookeeper-server-start /usr/local/etc/kafka/zookeeper.properties &

# Start Kafka broker (in another terminal)
kafka-server-start /usr/local/etc/kafka/server.properties &
```

**On Linux/Ubuntu:**
```bash
wget https://archive.apache.org/dist/kafka/3.5.0/kafka_2.13-3.5.0.tgz
tar -xzf kafka_2.13-3.5.0.tgz
cd kafka_2.13-3.5.0

# Start Zookeeper
bin/zookeeper-server-start.sh config/zookeeper.properties &

# Start Kafka (in another terminal)
bin/kafka-server-start.sh config/server.properties &
```

**On Windows (PowerShell):**
```powershell
# Download from: https://kafka.apache.org/downloads
# Extract and navigate to the directory

# Start Zookeeper
.\bin\windows\zookeeper-server-start.bat .\config\zookeeper.properties

# Start Kafka (in another PowerShell window)
.\bin\windows\kafka-server-start.bat .\config\server.properties
```

### Step 2: Install & Start MongoDB Locally

**On macOS:**
```bash
brew tap mongodb/brew
brew install mongodb-community

brew services start mongodb-community
```

**On Linux/Ubuntu:**
```bash
sudo apt-get install -y mongodb

sudo systemctl start mongodb
sudo systemctl enable mongodb
```

**On Windows:**
```powershell
# Download from: https://www.mongodb.com/try/download/community
# Run the installer and select "Run service as Network Service"
# MongoDB will auto-start
```

**Or use Docker for MongoDB only:**
```bash
docker run -d -p 27017:27017 -e MONGO_INITDB_ROOT_USERNAME=admin -e MONGO_INITDB_ROOT_PASSWORD=admin123 mongo:7.0
```

### Step 3: Verify Services

**Check Kafka:**
```bash
# List topics (should be empty initially)
kafka-topics --list --bootstrap-server localhost:9092
```

**Check MongoDB:**
```bash
# Connect to MongoDB
mongosh --username admin --password admin123 --authenticationDatabase admin
# Type: exit
```

---

## Step 4: Set OpenAI API Key

### Get OpenAI API Key
1. Visit https://platform.openai.com/api-keys
2. Create a new API key
3. Copy the key

### Set Environment Variable

**On Linux/macOS (Bash):**
```bash
export OPENAI_API_KEY="sk-your-api-key-here"
```

**On Windows (PowerShell):**
```powershell
$env:OPENAI_API_KEY="sk-your-api-key-here"
```

**Or add to application.properties:**
```properties
spring.ai.openai.api-key=sk-your-api-key-here
```

---

## Step 5: Build & Run the Application

### Build with Maven
```bash
cd /workspaces/choco/crypto-pipeline

# Clean and build
mvn clean package -DskipTests

# Or just compile without tests
mvn clean compile
```

### Run the Application

**Using Maven Spring Boot Plugin:**
```bash
mvn spring-boot:run
```

**Or build JAR and run:**
```bash
mvn clean package
java -jar target/crypto-pipeline-1.0.0.jar
```

**With OpenAI API Key (if not set as environment variable):**
```bash
OPENAI_API_KEY="sk-your-key" mvn spring-boot:run
```

### Expected Startup Logs
```
2025-01-13 10:15:23.456 [main] INFO com.example.cryptopipeline.CryptoPipelineApplication - Starting CryptoPipelineApplication
...
2025-01-13 10:15:28.123 [main] INFO org.springframework.boot.web.embedded.tomcat.TomcatWebServer - Tomcat started on port(s): 8080
2025-01-13 10:15:30.456 [AnomalyDetectionThread] INFO com.example.cryptopipeline.service.AnomalyDetectionService - Starting anomaly detection service...
```

**Application is ready when you see:**
```
Anomaly detection streaming job started successfully
```

---

## Step 6: Test the Application

### Create Kafka Topic (if using local Kafka)
```bash
kafka-topics --create --topic market-data --bootstrap-server localhost:9092 --partitions 1 --replication-factor 1
```

### Option A: Using curl

**Start Anomaly Detection:**
```bash
curl -X POST http://localhost:8080/api/anomaly-detection/start
```

**Check Status:**
```bash
curl http://localhost:8080/api/anomaly-detection/status
```

**Get Anomalies (after waiting 30+ seconds):**
```bash
curl http://localhost:8080/api/market-alerts/anomalies | json_pp
```

**Get Statistics:**
```bash
curl http://localhost:8080/api/market-alerts/stats | json_pp
```

**Get Price History:**
```bash
curl http://localhost:8080/api/sentiment/price-history/BTC/USD?limit=10 | json_pp
```

**Generate Sentiment (manual test):**
```bash
curl -X POST "http://localhost:8080/api/sentiment/analyze?symbol=BTC/USD&currentPrice=42750&movingAverage=45000&percentageChange=-0.05" | json_pp
```

### Option B: Using Postman

1. Open Postman
2. Create requests:

**POST** `/api/anomaly-detection/start`
- No body needed
- Expected: `"Anomaly detection streaming job started"`

**GET** `/api/market-alerts/stats`
- Expected: JSON with total_alerts, anomalies, normal, critical counts

**GET** `/api/market-alerts/anomalies`
- Expected: Array of anomaly alerts with sentiment data

**POST** `/api/sentiment/analyze`
- Params: symbol, currentPrice, movingAverage, percentageChange
- Expected: One-sentence sentiment analysis

### Option C: Using Browser

1. Open http://localhost:8080
2. Test endpoints via REST client browser extension or use curl commands above

---

## Monitoring & Logs

### Watch Real-Time Logs
```bash
# In the terminal where app is running, you'll see:
# - Price publications every 2 seconds
# - Spark processing batches
# - MongoDB writes
# - LLM API calls and responses
```

### MongoDB Query

**Connect to MongoDB:**
```bash
mongosh --username admin --password admin123 --authenticationDatabase admin

# In mongosh shell:
use crypto-pipeline
db.market_alerts.find().limit(5).pretty()
db.price_history.find().limit(10).pretty()
db.market_alerts.find({isAnomaly: true}).pretty()
```

---

## Troubleshooting

### Port Already in Use
```bash
# Kill process using port 8080
# Linux/macOS:
lsof -i :8080
kill -9 <PID>

# Windows (PowerShell):
Get-Process -Id (Get-NetTCPConnection -LocalPort 8080).OwningProcess | Stop-Process
```

### Kafka Connection Issues
```bash
# Check if Kafka is running
kafka-broker-api-versions --bootstrap-server localhost:9092

# Or check ports
netstat -an | grep 9092  # Linux/macOS
netstat -an | findstr 9092  # Windows
```

### MongoDB Connection Issues
```bash
# Test MongoDB connection
mongosh --username admin --password admin123
```

### OpenAI API Errors
- Check API key is valid: https://platform.openai.com/api-keys
- Ensure account has credits
- Check rate limits aren't exceeded
- Disable LLM if having issues: `app.llm.enabled=false`

### Spring Boot Won't Start
```bash
# Check logs carefully - they indicate the issue
# Common: Port 8080 in use, Kafka/MongoDB not running

# Verify Java version:
java -version  # Should be 17+

# Clear Maven cache and rebuild:
mvn clean install -U
```

---

## Expected Behavior

### Without LLM Issues:
1. **Producer**: Publishes crypto prices every 2 seconds
2. **Spark**: Processes prices, detects anomalies (5% threshold)
3. **MongoDB**: Stores normal and anomaly records
4. **LLM**: Generates sentiment for anomalies (~2-3 sec per analysis)
5. **APIs**: Query data via REST endpoints

### Sample Data Flow:
```
Time: 10:15:30
↓
CryptoPriceProducer sends: {"symbol": "BTC/USD", "price": 45000, "timestamp": ...}
↓
Spark receives from Kafka
↓
Anomaly check: price vs 30-sec moving average
↓
Normal price: Saved to MongoDB
↓
If anomaly (>5% drop):
  - Saved to MongoDB
  - Last 10 prices retrieved from price_history
  - Sent to GPT-4 for sentiment analysis
  - Sentiment stored in market_alerts
```

---

## Configuration Files

### application.properties
Location: `src/main/resources/application.properties`

Key settings:
- `spring.kafka.bootstrap-servers`: Kafka broker address
- `spring.data.mongodb.uri`: MongoDB connection URI
- `spring.ai.openai.api-key`: OpenAI API key
- `app.llm.enabled`: Enable/disable LLM analysis

---

## Next Steps

1. ✅ Run application
2. ✅ Wait 30 seconds for services to initialize
3. ✅ Check logs for anomalies
4. ✅ Query MongoDB or via REST APIs
5. ✅ Test sentiment analysis manually
6. ✅ Monitor performance and adjust parameters

---

## Quick Reference Commands

```bash
# Build
mvn clean package -DskipTests

# Run
mvn spring-boot:run

# Check Kafka
kafka-topics --list --bootstrap-server localhost:9092

# Check MongoDB
mongosh --username admin --password admin123

# Query market alerts
curl http://localhost:8080/api/market-alerts/stats

# Stop app
Ctrl+C

# Stop Docker services
docker-compose down

# View logs
docker-compose logs -f kafka
docker-compose logs -f mongodb
```

---

## Support

For issues:
1. Check logs carefully
2. Verify all services running
3. Check port availability
4. Verify API keys
5. Enable debug logging: `logging.level.com.example.cryptopipeline=DEBUG`
