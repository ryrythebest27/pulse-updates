import {LIMITS} from './protocol.mjs';

/** Only scores, cached public identity, public trust keys and rate budgets enter SQLite. */
export class RelayStore {
  constructor(sql){
    this.sql=sql;
    for(const statement of [
      'CREATE TABLE IF NOT EXISTS relay_profiles (uuid TEXT PRIMARY KEY, name TEXT NOT NULL, expires INTEGER NOT NULL, updated INTEGER NOT NULL)',
      'CREATE TABLE IF NOT EXISTS relay_scores (uuid TEXT PRIMARY KEY, name TEXT NOT NULL, tier INTEGER NOT NULL, amount REAL NOT NULL, flight INTEGER NOT NULL, updated INTEGER NOT NULL)',
      'CREATE INDEX IF NOT EXISTS relay_industry ON relay_scores (tier DESC, amount DESC, uuid ASC)',
      'CREATE INDEX IF NOT EXISTS relay_flight ON relay_scores (flight DESC, uuid ASC)',
      'CREATE TABLE IF NOT EXISTS relay_rates (uuid TEXT PRIMARY KEY, state TEXT NOT NULL, updated INTEGER NOT NULL)',
      'CREATE TABLE IF NOT EXISTS relay_meta (key TEXT PRIMARY KEY, value TEXT NOT NULL, updated INTEGER NOT NULL)'
    ])sql.exec(statement);
  }
  rows(query,...params){return this.sql.exec(query,...params).toArray();}
  meta(key){return this.rows('SELECT value, updated FROM relay_meta WHERE key = ?',key)[0]??null;}
  saveMeta(key,value,now){this.sql.exec('INSERT INTO relay_meta (key,value,updated) VALUES (?,?,?) ON CONFLICT(key) DO UPDATE SET value=excluded.value,updated=excluded.updated',key,JSON.stringify(value),now);}
  profile(uuid,now){const row=this.rows('SELECT name, expires FROM relay_profiles WHERE uuid = ?',uuid)[0];return row&&row.expires>now?row:null;}
  saveProfile(uuid,name,now,notAfter=now+LIMITS.cacheMs){
    if(!this.rows('SELECT uuid FROM relay_profiles WHERE uuid = ?',uuid).length&&this.rows('SELECT COUNT(*) AS n FROM relay_profiles')[0].n>=LIMITS.accounts)this.sql.exec('DELETE FROM relay_profiles WHERE uuid IN (SELECT uuid FROM relay_profiles ORDER BY updated ASC,uuid ASC LIMIT 1)');
    this.sql.exec('INSERT INTO relay_profiles (uuid,name,expires,updated) VALUES (?,?,?,?) ON CONFLICT(uuid) DO UPDATE SET name=excluded.name,expires=excluded.expires,updated=excluded.updated',uuid,name,Math.min(now+LIMITS.cacheMs,notAfter),now);
  }
  rates(uuid){const row=this.rows('SELECT state FROM relay_rates WHERE uuid = ?',uuid)[0];if(!row)return {};try{return JSON.parse(row.state);}catch{return {};}}
  saveRates(uuid,state,now){
    if(!this.rows('SELECT uuid FROM relay_rates WHERE uuid = ?',uuid).length&&this.rows('SELECT COUNT(*) AS n FROM relay_rates')[0].n>=LIMITS.accounts*2)this.sql.exec('DELETE FROM relay_rates WHERE uuid IN (SELECT uuid FROM relay_rates ORDER BY updated ASC,uuid ASC LIMIT 1)');
    this.sql.exec('INSERT INTO relay_rates (uuid,state,updated) VALUES (?,?,?) ON CONFLICT(uuid) DO UPDATE SET state=excluded.state,updated=excluded.updated',uuid,JSON.stringify(state),now);
  }
  score(uuid,name,tier,amount,flight,now){
    const old=this.rows('SELECT tier,amount,flight FROM relay_scores WHERE uuid = ?',uuid)[0];
    if(!old&&this.rows('SELECT COUNT(*) AS n FROM relay_scores')[0].n>=LIMITS.accounts)return false;
    const better=!old||tier>old.tier||tier===old.tier&&amount>old.amount;
    this.sql.exec('INSERT INTO relay_scores (uuid,name,tier,amount,flight,updated) VALUES (?,?,?,?,?,?) ON CONFLICT(uuid) DO UPDATE SET name=excluded.name,tier=excluded.tier,amount=excluded.amount,flight=excluded.flight,updated=excluded.updated',uuid,name,better?tier:old.tier,better?amount:old.amount,Math.max(flight,old?.flight??0),now);return true;
  }
  boards(){return {t:'boards',industry:this.rows('SELECT uuid,name,tier,amount AS log FROM relay_scores ORDER BY tier DESC,amount DESC,uuid ASC LIMIT ?',LIMITS.board),flight:this.rows('SELECT uuid,name,flight AS score FROM relay_scores ORDER BY flight DESC,uuid ASC LIMIT ?',LIMITS.board)};}
}
