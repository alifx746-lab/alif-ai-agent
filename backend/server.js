import 'dotenv/config';
import express from 'express';
import helmet from 'helmet';
import cors from 'cors';
import rateLimit from 'express-rate-limit';
import { google } from 'googleapis';
import pg from 'pg';
import crypto from 'node:crypto';

const app = express();
const PORT = Number(process.env.PORT || 8080);
const required = ['GOOGLE_CLIENT_ID','GOOGLE_CLIENT_SECRET','GOOGLE_REDIRECT_URI','DATABASE_URL','TOKEN_ENCRYPTION_KEY'];
const missing = required.filter(k => !process.env[k]);
const keyHex = process.env.TOKEN_ENCRYPTION_KEY || '';
const encryptionKey = /^[a-f0-9]{64}$/i.test(keyHex) ? Buffer.from(keyHex,'hex') : null;
const pool = process.env.DATABASE_URL ? new pg.Pool({connectionString:process.env.DATABASE_URL,ssl:process.env.NODE_ENV==='production'?{rejectUnauthorized:false}:undefined}) : null;
const pendingStates = new Map();
const oauthReady = () => !missing.length && Boolean(encryptionKey) && Boolean(pool);

app.set('trust proxy', 1);
app.use(helmet());
app.use(cors({origin:(origin,cb)=>{const allowed=(process.env.FRONTEND_ORIGIN||'').split(',').map(x=>x.trim()).filter(Boolean);if(!origin||allowed.includes(origin))return cb(null,true);cb(new Error('Origin not allowed'));},credentials:true}));
app.use(express.json({limit:'1mb'}));
app.use('/api/',rateLimit({windowMs:60_000,limit:60,standardHeaders:true,legacyHeaders:false}));

function oauthClient(){return new google.auth.OAuth2(process.env.GOOGLE_CLIENT_ID,process.env.GOOGLE_CLIENT_SECRET,process.env.GOOGLE_REDIRECT_URI);}
function encrypt(value){const iv=crypto.randomBytes(12),cipher=crypto.createCipheriv('aes-256-gcm',encryptionKey,iv);const body=Buffer.concat([cipher.update(JSON.stringify(value),'utf8'),cipher.final()]);return [iv.toString('base64'),cipher.getAuthTag().toString('base64'),body.toString('base64')].join('.');}
function decrypt(value){const [iv,tag,body]=value.split('.');const decipher=crypto.createDecipheriv('aes-256-gcm',encryptionKey,Buffer.from(iv,'base64'));decipher.setAuthTag(Buffer.from(tag,'base64'));return JSON.parse(Buffer.concat([decipher.update(Buffer.from(body,'base64')),decipher.final()]).toString('utf8'));}
async function initDb(){if(!pool)return;await pool.query(`CREATE TABLE IF NOT EXISTS nexora_google_connections(user_id TEXT PRIMARY KEY,email TEXT NOT NULL,encrypted_tokens TEXT NOT NULL,created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW())`);}
async function getConnection(userId){const r=await pool.query('SELECT email,encrypted_tokens FROM nexora_google_connections WHERE user_id=$1',[userId]);return r.rows[0]||null;}
function requireOAuth(req,res,next){if(!oauthReady())return res.status(503).json({ok:false,error:'oauth_not_configured',message:'Backend OAuth configuration is incomplete.'});next();}
function requireUser(req,res,next){const id=String(req.header('x-nexora-user-id')||'').trim();if(!/^[a-zA-Z0-9._:@-]{3,180}$/.test(id))return res.status(400).json({ok:false,error:'missing_user_id',message:'Send a stable signed-in NEXORA user ID in X-Nexora-User-Id.'});req.userId=id;next();}

app.get('/api/health',(req,res)=>res.json({ok:true,service:'NEXORA Colab Connector Backend',oauthConfigured:oauthReady(),mode:'google-drive-colab-notebook',runtimeControl:'not-available-for-standard-colab'}));
app.post('/api/connectors/colab/start',requireOAuth,requireUser,(req,res)=>{const state=crypto.randomBytes(32).toString('hex');pendingStates.set(state,{userId:req.userId,expires:Date.now()+10*60_000});const url=oauthClient().generateAuthUrl({access_type:'offline',prompt:'consent',include_granted_scopes:true,scope:['openid','email','https://www.googleapis.com/auth/drive.file'],state});res.json({ok:true,auth_url:url});});
app.get('/api/connectors/colab/callback',requireOAuth,async(req,res)=>{try{const state=String(req.query.state||''),record=pendingStates.get(state);pendingStates.delete(state);if(!record||record.expires<Date.now())return res.status(400).send('OAuth state is invalid or expired. Return to NEXORA and connect again.');if(req.query.error)return res.status(400).send('Google authorization was not completed. Return to NEXORA.');const {tokens}=await oauthClient().getToken(String(req.query.code||''));const client=oauthClient();client.setCredentials(tokens);const oauth2=google.oauth2({version:'v2',auth:client});const profile=await oauth2.userinfo.get();const email=profile.data.email;if(!email)throw new Error('Google account email was not returned.');await pool.query(`INSERT INTO nexora_google_connections(user_id,email,encrypted_tokens) VALUES($1,$2,$3) ON CONFLICT(user_id) DO UPDATE SET email=EXCLUDED.email,encrypted_tokens=EXCLUDED.encrypted_tokens,updated_at=NOW()`,[record.userId,email,encrypt(tokens)]);const frontend=(process.env.FRONTEND_ORIGIN||'').split(',')[0];res.redirect(frontend?frontend+'/?colab_connected=true':'/api/connectors/colab/status');}catch(e){console.error('OAuth callback failed:',e.message);res.status(500).send('Google connection failed. Check backend logs and OAuth configuration.');}});
app.get('/api/connectors/colab/status',requireOAuth,requireUser,async(req,res)=>{const row=await getConnection(req.userId);res.json({ok:true,connected:Boolean(row),account:row?.email||null});});
app.delete('/api/connectors/colab/disconnect',requireOAuth,requireUser,async(req,res)=>{await pool.query('DELETE FROM nexora_google_connections WHERE user_id=$1',[req.userId]);res.json({ok:true,connected:false});});
app.post('/api/connectors/colab/notebooks',requireOAuth,requireUser,async(req,res)=>{try{const row=await getConnection(req.userId);if(!row)return res.status(401).json({ok:false,error:'not_connected'});const auth=oauthClient();auth.setCredentials(decrypt(row.encrypted_tokens));const drive=google.drive({version:'v3',auth});const title=String(req.body?.title||'NEXORA Training Notebook').slice(0,120);const notebook={nbformat:4,nbformat_minor:5,metadata:{colab:{name:title+'.ipynb',provenance:[]},kernelspec:{name:'python3',display_name:'Python 3'}},cells:[{cell_type:'markdown',metadata:{},source:['# '+title+'\\n','Created by NEXORA AI. Review all code before running.']},{cell_type:'code',execution_count:null,metadata:{},outputs:[],source:['print("NEXORA AI training notebook is ready")']} ]};const file=await drive.files.create({requestBody:{name:title+'.ipynb',mimeType:'application/vnd.google.colaboratory'},media:{mimeType:'application/json',body:JSON.stringify(notebook)},fields:'id,name,webViewLink'});res.status(201).json({ok:true,fileId:file.data.id,name:file.data.name,driveUrl:file.data.webViewLink,colabUrl:'https://colab.research.google.com/drive/'+file.data.id,execution:'Open the notebook in Colab and run it there; standard Colab runtime execution is not remotely controlled by this backend.'});}catch(e){console.error('Notebook creation failed:',e.message);res.status(500).json({ok:false,error:'notebook_creation_failed',message:'Could not create notebook in Drive. Check Google Drive permissions and backend logs.'});}});
app.use((err,req,res,next)=>{console.error(err.message);res.status(500).json({ok:false,error:'internal_error'});});
await initDb().catch(e=>{console.error('Database initialization failed:',e.message);process.exit(1);});
app.listen(PORT,()=>console.log('NEXORA Colab Connector listening on '+PORT));
