AZAN PROXY MAKER - COMPLETE DEPLOYMENT INSTRUCTIONS

🚀 QUICK START:

1. Extract all files to a folder
2. Navigate to backend folder
3. Run: chmod +x *.sh
4. Run: ./download-libs.sh
5. Run: ./build.sh
6. Run: ./run.sh
7. Open http://localhost:8080 in browser

📋 FEATURES:

✅ Complete Authentication System
   - User registration & login
   - Admin panel (AzanKhan07 / MalikAzan7)
   - Session management with tokens

✅ Real Proxy Management
   - Request proxies by type/country
   - Live progress tracking
   - Proxy validation simulation
   - Credit system

✅ Admin Dashboard
   - User management
   - Provider monitoring
   - Audit logs
   - System statistics

✅ Database & API
   - In-memory database
   - RESTful API endpoints
   - Real-time progress updates
   - Credit management

🔧 TECHNICAL DETAILS:

Port: 8080
Admin: AzanKhan07 / MalikAzan7
Default Credits: 100 for new users

📁 API ENDPOINTS:

POST /api/login
POST /api/register  
POST /api/request-proxies
GET  /api/request-status?requestId=xxx
GET  /api/my-proxies
POST /api/billing/purchase
GET  /api/admin/stats
GET  /api/admin/providers
GET  /api/admin/users
GET  /api/admin/logs

🛠️ TROUBLESHOOTING:

1. Java not found: Install Java 8 or higher
2. Port 8080 busy: Change PORT in Server.java
3. Library errors: Run ./download-libs.sh again
4. Windows users: Use start.bat instead of .sh files

📞 SUPPORT:

All main functionality included:
- Real backend with database
- Working authentication
- Proxy request workflow
- Admin panel
- Credit system
- Responsive UI