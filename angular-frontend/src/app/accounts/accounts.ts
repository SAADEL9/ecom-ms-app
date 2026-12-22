import { Component ,inject} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {AsyncPipe, DatePipe, DecimalPipe} from '@angular/common';
import {Account, AccountListState, RequestStatus} from '../model/account.model';
import {catchError, map, Observable, of} from 'rxjs';
import {GATEWAY_URL} from '../api';

@Component({
  imports: [
    AsyncPipe, DatePipe, DecimalPipe
  ],
  selector: 'app-accounts',
  styleUrl: './accounts.css',
  templateUrl: './accounts.html',
})
export class Accounts {
  private http= inject(HttpClient);
  accounts$ : Observable<AccountListState>=this.http.get<Account[]>
  (`${GATEWAY_URL}/EBANK-SERVICE/accounts`)
    .pipe(
      map(resp=>{
        return {accounts:resp, status:RequestStatus.SUCCESS}
      }),
      catchError((err, caught)=>
      {
        return of({status:RequestStatus.ERROR , errorMessage: err.statusText})
      })
    )
}
